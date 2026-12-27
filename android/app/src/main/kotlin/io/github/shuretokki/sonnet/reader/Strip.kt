package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.sonnet.plugin.ChapterPath

private const val WORDS_PER_MIN = 230

// "Chapter 3: Name", "3. Name" and "Ch 3 - Name" all hold a number.
private val numbered = Regex(
    """^(?:chapter|ch\.?|episode|ep\.?)?\s*(\d+(?:\.\d+)?)\s*[:.–—-]\s*(\S.*)$""",
    RegexOption.IGNORE_CASE
)
private val spaces = Regex("""\s+""")

/** Chapter name split into its number and what follows. */
internal data class ChapterName(val number: String?, val name: String)

internal fun String.chapterName(): ChapterName {
    val parts = numbered.find(trim())?.groupValues
        ?: return ChapterName(null, this)
    return ChapterName(parts[1], parts[2])
}

/** Chapter whose text is loaded. */
internal data class ReadyChapter(
    val path: ChapterPath,
    val title: String,
    val blocks: List<ChapterBlock>
) {
    val heading = title.chapterName()

    // a title comes before its text, and an ending comes after.
    val itemCount = blocks.size + 2

    private val words by lazy {
        blocks.runningFold(0) { sum, block ->
            sum + block.wordCount()
        }
    }

    /**
     * Estimate reading time.
     *
     * @param item Index of a first visible item in this chapter.
     * @return Minutes until its end, at least 1. Null without words.
     */
    fun minutesLeft(item: Int = 0): Int? {
        val total = words.last()
        val read = words[(item - 1).coerceIn(words.indices)]
        val left = (total - read + WORDS_PER_MIN - 1) / WORDS_PER_MIN
        return left.coerceAtLeast(1).takeIf { total > 0 }
    }
}

private fun ChapterBlock.wordCount(): Int {
    val text: AnnotatedString? = when (this) {
        is ChapterBlock.Paragraph -> text
        is ChapterBlock.Quote -> text
        is ChapterBlock.Heading -> text
        else -> null
    }
    return text?.trim()?.split(spaces)?.count { it.isNotEmpty() } ?: 0
}

/**
 * Where a list position falls.
 *
 * @property first List index where this chapter starts.
 * @property item Index within this chapter.
 */
internal data class Spot(
    val chapter: ReadyChapter,
    val first: Int,
    val item: Int
) {
    /** Last index within this chapter. */
    val last get() = chapter.itemCount - 1
}

/** Chapters that follow each other in one scrolling list. */
internal data class Strip(val chapters: List<ReadyChapter>) {
    fun spot(index: Int): Spot {
        var first = 0
        for (chapter in chapters) {
            val inside = index < first + chapter.itemCount
            if (inside || chapter === chapters.last()) {
                return Spot(chapter, first, index - first)
            }
            first += chapter.itemCount
        }
        error("A strip holds at least one chapter")
    }
}
