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

internal const val FIRST_CHAPTER_PAGE = 1
private const val MAX_RATING_POINTS = 5.0
private const val UNKNOWN_STATUS = "Unknown"

internal fun novelWebsite(site: PluginSite?, path: NovelPath): String? =
    resolveWebAddress(site?.text, path.text)

internal fun novelWebsite(
    site: PluginSite?,
    path: ChapterPath
): String? = resolveWebAddress(site?.text, path.text)

internal fun resolveWebAddress(
    baseUrl: String?,
    address: String
): String? {
    val url = address.toHttpUrlOrNull()
        ?: baseUrl?.toHttpUrlOrNull()?.resolve(address)
    return url?.toString()
}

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
