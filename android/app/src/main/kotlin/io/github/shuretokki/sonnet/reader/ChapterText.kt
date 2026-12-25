package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import io.github.shuretokki.sonnet.novel.novelWebsite
import io.github.shuretokki.sonnet.plugin.SourcePicture
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

private val omitted =
    setOf("script", "style", "iframe", "form", "template")
private val headings = setOf("h1", "h2", "h3", "h4", "h5", "h6")
private val hiddenStyle = Regex(
    """(?:^|;)\s*(?:display\s*:\s*none|""" +
        """visibility\s*:\s*(?:hidden|collapse))""" +
        """\s*(?:!\s*important\s*)?(?:;|$)""",
    RegexOption.IGNORE_CASE
)
private val htmlSpace = Regex("[ \t\n\r\u000C]+")
private val plain = SpanStyle()
private val inlineStyles = mapOf(
    "b" to SpanStyle(fontWeight = FontWeight.Bold),
    "strong" to SpanStyle(fontWeight = FontWeight.Bold),
    "i" to SpanStyle(fontStyle = FontStyle.Italic),
    "em" to SpanStyle(fontStyle = FontStyle.Italic),
    "u" to SpanStyle(textDecoration = TextDecoration.Underline),
    "s" to SpanStyle(textDecoration = TextDecoration.LineThrough),
    "strike" to SpanStyle(textDecoration = TextDecoration.LineThrough),
    "del" to SpanStyle(textDecoration = TextDecoration.LineThrough),
    "sup" to SpanStyle(baselineShift = BaselineShift.Superscript)
)

internal fun parseChapterText(
    html: String,
    picture: (String) -> SourcePicture?
): List<ChapterBlock> = buildList {
    val text = ChapterText(this, picture)
    text.visit(Jsoup.parse(html).body(), plain) {
        ChapterBlock.Paragraph(it)
    }
}

private typealias Block = (AnnotatedString) -> ChapterBlock

private class ChapterText(
    private val blocks: MutableList<ChapterBlock>,
    private val picture: (String) -> SourcePicture?
) {
    private var text = AnnotatedString.Builder()
    private var space = false
    private var lineBreak = false

    fun visit(node: Node, style: SpanStyle, block: Block) {
        when (node) {
            is TextNode -> append(node.getWholeText(), style)
            is Element -> element(node, style, block)
        }
    }

    private fun element(el: Element, style: SpanStyle, block: Block) {
        val tag = el.normalName()
        if (tag in omitted || el.isHidden()) return
        when (tag) {
            "br" -> if (lineBreak) flush(block) else lineBreak = true

            "hr" -> {
                flush(block)
                blocks += ChapterBlock.Separator
            }

            "img" -> {
                val image = picture(el.pictureAddress()) ?: return
                flush(block)
                blocks += ChapterBlock.Picture(image, el.attr("alt"))
            }

            else -> children(el, style, block)
        }
    }

    private fun children(el: Element, style: SpanStyle, block: Block) {
        val tag = el.normalName()
        val kind: Block = when {
            tag in headings -> { txt -> ChapterBlock.Heading(txt) }
            tag == "blockquote" -> { txt -> ChapterBlock.Quote(txt) }
            else -> block
        }
        val boundary = el.isBlock || tag == "body"
        if (boundary) flush(block)
        val next = inlineStyles[tag]?.let(style::withInline) ?: style
        for (child in el.childNodes()) visit(child, next, kind)
        if (boundary) flush(kind)
    }

    private fun append(raw: String, style: SpanStyle) {
        val normalized = htmlSpace.replace(raw, " ")
        val content = normalized.trim(' ')
        if (content.isNotEmpty()) {
            when {
                text.length == 0 -> Unit
                lineBreak -> text.append("\n")
                space || normalized.startsWith(' ') -> text.append(" ")
            }
            val start = text.length
            text.append(content)
            if (style != plain) text.addStyle(style, start, text.length)
            lineBreak = false
        }
        space = normalized.endsWith(' ')
    }

    private fun flush(block: Block) {
        if (text.length > 0) {
            blocks += block(text.toAnnotatedString())
            text = AnnotatedString.Builder()
        }
        space = false
        lineBreak = false
    }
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

internal fun chapterPictureAddress(
    address: String,
    chapter: String,
    site: String?
): String? = when {
    address.isBlank() -> null

    address.startsWith("data:image/", true) -> address

    else -> novelWebsite(novelWebsite(site, chapter), address)
        ?: novelWebsite(site, address)
}

private fun Element.isHidden() = hasAttr("hidden") ||
    attr("aria-hidden").equals("true", ignoreCase = true) ||
    hiddenStyle.containsMatchIn(attr("style"))

private fun SpanStyle.withInline(next: SpanStyle): SpanStyle {
    val lines = listOfNotNull(textDecoration, next.textDecoration)
    if (lines.isEmpty()) return merge(next)
    return merge(
        next.copy(textDecoration = TextDecoration.combine(lines))
    )
}
