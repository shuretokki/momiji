package io.github.shuretokki.momiji.reader

import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.reader.comic.ComicSize

private const val LOAD_AHEAD_SHARE = 0.8
private const val WORDS_PER_MIN = 230
internal const val FIRST_CHAPTER_BLOCK_INDEX = 1

// "Chapter 3: Name", "3. Name" and "Ch 3 - Name" all hold a number.
private val numbered = Regex(
    """^(?:chapter|ch\.?|episode|ep\.?)?\s*(\d+(?:\.\d+)?)\s*[:.–—-]\s*(\S.*)$""",
    RegexOption.IGNORE_CASE
)
private val spaces = Regex("""\s+""")

/** Hold at least one loaded chapter in a single scrolling list. */
internal data class Strip(val chapters: List<ReadyChapter>) {
    /**
     * Find the preload point without counting headings or endings.
     *
     * @return Index at 80% of the last chapter or its empty ending.
     */
    fun loadAheadIndex(): Int {
        val last = chapters.last()
        val first = chapters.sumOf { it.itemCount } - last.itemCount
        val blocks = last.blocks.size
        val count = kotlin.math.ceil(blocks * LOAD_AHEAD_SHARE).toInt()
        return first + count.coerceAtLeast(FIRST_CHAPTER_BLOCK_INDEX)
    }

    /**
     * Check whether reading is far enough to prepare a next chapter.
     *
     * @param lastVisibleIndex Zero-based list index of a final visible
     *     item.
     * @return True at or past 80% of content in a last loaded chapter.
     */
    fun reachesLoadAhead(lastVisibleIndex: Int) =
        lastVisibleIndex >= loadAheadIndex()

    /**
     * Locate a chapter and its item from a scrolling list index.
     *
     * @param index Zero-based list index, including titles and endings.
     * @return Chapter and local index, using a final chapter for an
     *     index past its end.
     */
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

/** Keep a chapter title with its number separate, when present. */
internal data class ChapterName(val number: String?, val name: String)

/**
 * Split a numbered title at its chapter or episode delimiter.
 *
 * @return Number and remaining title, or a null number and unchanged
 *     title if no numbered prefix matches.
 */
internal fun String.chapterName(): ChapterName {
    val parts = numbered.find(trim())?.groupValues
        ?: return ChapterName(null, this)
    return ChapterName(parts[1], parts[2])
}

/** Hold loaded text or pictures for one chapter in a scrolling list. */
internal data class ReadyChapter(
    val path: ChapterPath,
    val title: String,
    val blocks: List<ChapterBlock>
) {
    val heading = title.chapterName()

    /**
     * Count comic picture blocks regardless of image download status.
     *
     * A null count means a chapter has no comic picture blocks.
     */
    val comicPageCount = blocks.count {
        it is ChapterBlock.Picture && it.isComic
    }.takeIf { it > 0 }
    val hasComicPictures = comicPageCount != null
    val isComic = comicPageCount == blocks.size

    // saved indices count comic headers even when their height is zero.
    val itemCount = blocks.size + 2

    private val words by lazy {
        blocks.runningFold(0) { sum, block ->
            sum + block.wordCount()
        }
    }

    /**
     * Check whether every comic picture has known dimensions.
     *
     * @param sizes Known dimensions by source picture.
     * @return True when no comic picture lacks dimensions, including
     *     chapters without comic pictures.
     */
    fun hasAllComicSizes(sizes: Map<SourcePicture, ComicSize>) =
        !hasComicPictures || blocks.none {
            it is ChapterBlock.Picture && it.isComic &&
                it.picture !in sizes
        }

    /**
     * Estimate reading time from words still below a reading position.
     *
     * @param item Zero-based index of a first visible chapter item.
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
 * Locate a list position within one chapter.
 *
 * @property chapter Chapter at this list position.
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

    val progress get() = item / last.toFloat()

    val comicPicture get() =
        (
            chapter.blocks.getOrNull(item - FIRST_CHAPTER_BLOCK_INDEX)
                as? ChapterBlock.Picture
            )
            ?.takeIf { it.isComic }?.picture

    val isComicPicture get() = comicPicture != null

    /**
     * Check whether visible items qualify this chapter as read.
     *
     * @param lastVisibleIndex Zero-based index of a final visible item.
     * @param sizes Known dimensions by source picture.
     * @return True if visibility reaches this chapter's last item and
     *     every comic picture has known dimensions.
     */
    fun canFinishChapter(
        lastVisibleIndex: Int,
        sizes: Map<SourcePicture, ComicSize>
    ) = lastVisibleIndex >= first + last &&
        chapter.hasAllComicSizes(sizes)
}
