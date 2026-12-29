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

private const val PASSAGE_LIMIT = 1_000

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
 * @param progress Reports the current one-based block index.
 * @return A separate chapter with the original block indices.
 */
internal suspend fun translateChapter(
    chapter: ReadyChapter,
    source: PassageLanguage,
    target: PassageLanguage,
    progress: (Int) -> Unit
): ReadyChapter {
    require(source != target)
    val options = TranslatorOptions.Builder()
        .setSourceLanguage(source.tag)
        .setTargetLanguage(target.tag)
        .build()
    val wifi = DownloadConditions.Builder().requireWifi().build()
    return Translation.getClient(options).use { client ->
        client.downloadModelIfNeeded(wifi).await()
        val translated = chapter.blocks.mapIndexed { index, block ->
            currentCoroutineContext().ensureActive()
            progress(index + 1)
            block.translated { client.translate(it).await() }
        }
        chapter.copy(blocks = translated)
    }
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
