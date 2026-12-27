package io.github.shuretokki.sonnet.content

import androidx.core.text.HtmlCompat
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.PluginSite
import io.github.shuretokki.sonnet.plugin.SourceNovel
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Turn source text into plain text for display.
 *
 * @return Text with HTML decoded and surrounding space removed.
 *     May be empty.
 */
internal fun String.novelText(): String =
    if ('<' in this || '&' in this) {
        HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString().trim()
    } else {
        trim()
    }

/**
 * Prepare source metadata and chapter links for display.
 *
 * @return A copy with plain text and cleaned chapters. An unknown
 *     status or a rating outside zero to [MAX_RATING_POINTS] is null.
 */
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

internal const val FIRST_CHAPTER_PAGE = 1
private const val MAX_RATING_POINTS = 5.0
private const val UNKNOWN_STATUS = "Unknown"

/**
 * Prepare chapter names and dates and keep one link per path.
 *
 * Keep each path's first link. Give blank names a one-based position
 * from this list of unique links before sorting.
 *
 * @return Display links sorted by chapter number if all numbers are
 *     finite. Otherwise, keep input order. Empty input stays empty.
 */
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

/**
 * Format a release timestamp as a local calendar date.
 *
 * @param text Release timestamp with a UTC offset, or display text.
 * @param zone Time zone used to choose a calendar date.
 * @param locale Locale used for medium-length date formatting.
 * @return Formatted date, or trimmed plain text if parsing fails.
 *     Blank input gives an empty string.
 */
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

/**
 * Find a web address that a reader can open for a novel.
 *
 * @param site Plugin website for relative paths, or null if absent.
 * @param path Absolute HTTP(S) address or relative novel link.
 * @return Resolved HTTP(S) address, or null if resolution fails.
 */
internal fun novelWebsite(site: PluginSite?, path: NovelPath): String? =
    resolveWebAddress(site?.text, path.text)

/**
 * Find a web address that a reader can open for a chapter.
 *
 * @param site Plugin website for relative paths, or null if absent.
 * @param path Absolute HTTP(S) address or relative chapter link.
 * @return Resolved HTTP(S) address, or null if resolution fails.
 */
internal fun novelWebsite(
    site: PluginSite?,
    path: ChapterPath
): String? = resolveWebAddress(site?.text, path.text)

/**
 * Resolve an HTTP(S) link from a source page.
 *
 * @param baseUrl Base HTTP(S) address, or null for absolute links only.
 * @param address Absolute HTTP(S) address or link relative to a base.
 * @return Absolute HTTP(S) address, or null if resolution fails.
 */
internal fun resolveWebAddress(
    baseUrl: String?,
    address: String
): String? {
    val url = address.toHttpUrlOrNull()
        ?: baseUrl?.toHttpUrlOrNull()?.resolve(address)
    return url?.toString()
}
