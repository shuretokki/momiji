package io.github.shuretokki.momiji.content

import org.jsoup.nodes.Element

/**
 * Read an image link with support for lazy loading and placeholders.
 *
 * Prefer a usable `src`, then a lazy-load address, then a first
 * `srcset` candidate. Preserve relative links.
 *
 * @return Selected link, or original trimmed `src` as a fallback.
 *     Returns an empty string when no address is available.
 */
internal fun Element.pictureAddress(): String {
    val src = attr("src").trim()
    val pixel = (attr("width") == "1" && attr("height") == "1") ||
        blankPixel.containsMatchIn(src.substringAfterLast('/'))
    if (src.isNotEmpty() && !src.startsWith("data:", true) && !pixel) {
        return src
    }
    val srcset = attr("srcset").trim()
    val token = srcset.takeWhile { !it.isWhitespace() }
    val first = if (token.startsWith("data:", true)) {
        token.trimEnd(',')
    } else {
        token.substringBefore(',')
    }
    return lazyAttrs.asSequence().map { attr(it).trim() }
        .firstOrNull(String::isNotEmpty) ?: first.ifEmpty { src }
}

private val lazyAttrs = listOf(
    "data-src",
    "data-lazy-src",
    "data-original"
)
private val blankPixel = Regex(
    "(?:blank|spacer|pixel|transparent)\\.",
    RegexOption.IGNORE_CASE
)
