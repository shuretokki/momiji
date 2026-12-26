package io.github.shuretokki.sonnet.novel

import androidx.core.text.HtmlCompat
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.navigation.NovelPage
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.SourceNovel
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal const val FIRST_CHAPTER_PAGE = 1
private const val MAX_RATING_POINTS = 5.0
private const val UNKNOWN_STATUS = "Unknown"

/** @property record What this phone keeps of this novel, or null. */
internal data class NovelState(
    val route: NovelPage,
    val sourceName: String,
    val website: String?,
    val novel: SourceNovel? = null,
    val load: LoadState<Unit> = LoadState.Loading,
    val page: Int = FIRST_CHAPTER_PAGE,
    val chapters: List<ChapterLink> = emptyList(),
    val record: NovelRecord? = null
) {
    val title get() = novel?.name?.ifBlank { route.name } ?: route.name
    val cover get() = novel?.cover ?: route.cover
    val totalPages get() = novel?.totalPages?.coerceAtLeast(1) ?: 1
    val firstChapter get() = novel?.chapters?.firstOrNull()

    // a first chapter can come from another list page.
    fun pageOf(chapter: ChapterLink) =
        if (chapter in chapters) page else FIRST_CHAPTER_PAGE

    /** Whether nothing about this novel has arrived yet. */
    val waiting get() = novel == null && load is LoadState.Loading
}

internal fun novelWebsite(site: String?, path: String): String? =
    (path.toHttpUrlOrNull() ?: site?.toHttpUrlOrNull()?.resolve(path))
        ?.toString()

internal fun String.novelText(): String =
    if ('<' in this || '&' in this) {
        HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString().trim()
    } else {
        trim()
    }

internal fun SourceNovel.cleanNovel() = copy(
    name = name.novelText(),
    author = author?.novelText(),
    status = status?.novelText()
        ?.takeUnless { it.equals(UNKNOWN_STATUS, ignoreCase = true) },
    summary = summary?.novelText(),
    genres = genres?.novelText(),
    rating = rating?.takeIf { it in 0.0..MAX_RATING_POINTS },
    chapters = chapters.cleanChapters()
)

internal fun releaseDate(
    text: String,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String = try {
    val date = OffsetDateTime.parse(text.trim())
        .atZoneSameInstant(zone).toLocalDate()
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(locale).format(date)
} catch (_: DateTimeParseException) {
    text.novelText()
}

internal fun SourceNovel.genreNames(): List<String> =
    genres.orEmpty().split(',').map(String::trim)
        .filter(String::isNotEmpty).distinct()

internal fun List<ChapterLink>.cleanChapters(): List<ChapterLink> {
    val links = distinctBy { it.path }.mapIndexed { idx, link ->
        link.copy(
            name = link.name.novelText().ifBlank { "#${idx + 1}" },
            releaseTime = link.releaseTime?.let { releaseDate(it) }
        )
    }
    return if (links.all { it.chapterNumber?.isFinite() == true }) {
        links.sortedBy { it.chapterNumber }
    } else {
        links
    }
}

internal fun List<ChapterLink>.visibleChapters(
    query: String,
    newestFirst: Boolean
): List<ChapterLink> {
    val term = query.trim()
    val links = if (newestFirst) asReversed() else this
    if (term.isEmpty()) return links
    val num = term.toDoubleOrNull()
    return links.filter {
        it.name.contains(term, ignoreCase = true) ||
            (num != null && it.chapterNumber == num)
    }
}
