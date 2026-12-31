package io.github.shuretokki.momiji.reader

import androidx.compose.ui.text.AnnotatedString
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val PASSAGE_LIMIT = 1_000
private const val PACK_WAIT_MS = 120_000L

internal val canTranslate: (ReadyChapter) -> Boolean = { chapter ->
    chapter.blocks.any {
        it is ChapterBlock.Paragraph ||
            it is ChapterBlock.Heading ||
            it is ChapterBlock.Quote
    }
}

internal enum class PassageLanguage(val tag: String) {
    Chinese(TranslateLanguage.CHINESE),
    English(TranslateLanguage.ENGLISH),
    Indonesian(TranslateLanguage.INDONESIAN),
    Japanese(TranslateLanguage.JAPANESE),
    Korean(TranslateLanguage.KOREAN),
    Spanish(TranslateLanguage.SPANISH);

    val label: String get() = Locale.forLanguageTag(tag).displayLanguage
}

/**
 * Translate a confirmed request, sharing one client across blocks.
 *
 * @param chapter Visible chapter to read without changing its source.
 * @param source Language the reader selected for this chapter.
 * @param target Language to display in the translation sheet.
 * @param mobile Allow mobile data for this request only.
 * @param progress Reports each one-based block index.
 * @return A translated copy, or null if waiting for packs timed out.
 */
internal suspend fun translateChapter(
    chapter: ReadyChapter,
    source: PassageLanguage,
    target: PassageLanguage,
    mobile: Boolean,
    progress: (Int) -> Unit
): ReadyChapter? {
    require(source != target)
    val options = TranslatorOptions.Builder()
        .setSourceLanguage(source.tag)
        .setTargetLanguage(target.tag)
        .build()
    return Translation.getClient(options).use { client ->
        withTimeoutOrNull(PACK_WAIT_MS) {
            client.downloadModelIfNeeded(packConditions(mobile)).await()
            Unit
        } ?: return null
        val translated = chapter.blocks.mapIndexed { index, block ->
            currentCoroutineContext().ensureActive()
            progress(index + 1)
            block.translated { client.translate(it).await() }
        }
        chapter.copy(blocks = translated)
    }
}

/**
 * Limit pack downloads to Wi-Fi unless a reader opts in.
 *
 * @param mobile Allow mobile data for this translation.
 * @return Network requirements for ML Kit.
 */
internal fun packConditions(mobile: Boolean): DownloadConditions {
    val builder = DownloadConditions.Builder()
    if (!mobile) return builder.requireWifi().build()
    return builder.build()
}

/**
 * Preserve picture positions and text roles in a translated chapter.
 *
 * @param convert Translate one bounded passage of plain text.
 * @return A translated block or the untouched non-text block.
 */
internal suspend fun ChapterBlock.translated(
    convert: suspend (String) -> String
): ChapterBlock = when (this) {
    is ChapterBlock.Paragraph -> copy(text = text.converted(convert))
    is ChapterBlock.Heading -> copy(text = text.converted(convert))
    is ChapterBlock.Quote -> copy(text = text.converted(convert))
    is ChapterBlock.Picture, ChapterBlock.Separator -> this
}

private suspend fun AnnotatedString.converted(
    convert: suspend (String) -> String
): AnnotatedString = AnnotatedString(
    buildString {
        var start = 0
        while (start < text.length) {
            currentCoroutineContext().ensureActive()
            val end = text.passageEnd(start)
            val part = text.substring(start, end)
            if (part.isBlank()) {
                append(part)
            } else {
                append(part.takeWhile(Char::isWhitespace))
                append(convert(part.trim()))
                append(part.takeLastWhile(Char::isWhitespace))
            }
            start = end
        }
    }
)

private fun String.passageEnd(start: Int): Int {
    val limit = start + PASSAGE_LIMIT
    if (limit >= length) return length
    val cut = indexOfLastBefore(start, limit)
    return when {
        cut >= start -> cut + 1
        this[limit].isLowSurrogate() -> limit - 1
        else -> limit
    }
}

private fun String.indexOfLastBefore(start: Int, limit: Int): Int {
    for (i in limit - 1 downTo start) {
        if (this[i].isWhitespace() || this[i] in "。！？") return i
    }
    return -1
}
