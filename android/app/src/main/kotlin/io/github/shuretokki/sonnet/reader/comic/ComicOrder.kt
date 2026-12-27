package io.github.shuretokki.sonnet.reader.comic

import io.github.shuretokki.sonnet.reader.ChapterBlock
import io.github.shuretokki.sonnet.reader.FIRST_CHAPTER_BLOCK_INDEX
import io.github.shuretokki.sonnet.reader.ReadyChapter
import io.github.shuretokki.sonnet.reader.Strip

private const val PICTURES_AHEAD = 4
private const val METERED_PICTURES_AHEAD = 2

/**
 * Prioritize pictures to open near a viewport and fetch farther ahead.
 *
 * Keep a final picture open when its ending is visible. Skip embedded
 * pictures outside an open window.
 *
 * @param entries Comic pictures in scrolling list order.
 * @param visible Inclusive zero-based indices of visible list items.
 * @param attempts Retry counts by zero-based list index.
 * @param metered Whether prefetch must use a smaller window.
 * @param endingPictureIndex Final comic picture's list index, or null
 *     when this strip has no comic ending.
 * @return Requests in load order, or empty when no picture is in
 *     demand.
 */
internal fun comicDemand(
    entries: List<ComicEntry>,
    visible: IntRange,
    attempts: Map<Int, Int>,
    metered: Boolean,
    endingPictureIndex: Int? = null
): List<ComicLoad> {
    val idx = endingPictureIndex
    val range = if (idx != null && idx + 1 in visible) {
        minOf(visible.first, idx)..visible.last
    } else {
        visible
    }
    val first = entries.indexOfFirst { it.listIndex in range }
    val last = entries.indexOfLast { it.listIndex in range }
    val order = comicLoadOrder(first, entries.size, metered, last)
    return order.mapNotNull {
        val entry = entries[it]
        val open = it in first - 1..last + 1
        if (open || !entry.picture.address.startsWith("data:", true)) {
            ComicLoad(entry, open, attempts[entry.listIndex] ?: 0)
        } else {
            null
        }
    }
}

/**
 * Put visible pictures first, then nearby pictures for prefetch.
 *
 * @param pageIndex Zero-based index of a first visible comic picture.
 * @param pageCount Number of comic pictures in this sequence.
 * @param metered Whether to limit how many pictures to fetch ahead.
 * @param lastVisiblePageIndex Inclusive index of a final visible
 *     comic picture.
 * @return Ordered picture indices, or an empty list if visible
 *     indices fall outside this sequence or are reversed.
 */
internal fun comicLoadOrder(
    pageIndex: Int,
    pageCount: Int,
    metered: Boolean,
    lastVisiblePageIndex: Int = pageIndex
): List<Int> {
    val last = lastVisiblePageIndex
    if (pageIndex !in 0..last || last >= pageCount) {
        return emptyList()
    }
    val max = if (metered) METERED_PICTURES_AHEAD else PICTURES_AHEAD
    val ahead = minOf(max, pageCount - 1 - last)
    val sides = listOf(last + 1, pageIndex - 1)
        .filter { it in 0 until pageCount }
    return (pageIndex..last).toList() + sides +
        (2..ahead).map { last + it }
}

/**
 * Find a picture that supplies an edge fade at a strip's ending.
 *
 * @return Zero-based list index of a final picture, or null if a
 *     final chapter is not a comic.
 */
internal fun Strip.endingPictureIndex(): Int? =
    chapters.last().takeIf { it.isComic }?.let {
        chapters.sumOf(ReadyChapter::itemCount) - 2
    }

/**
 * Index comic pictures for loading by exact scrolling list position.
 *
 * @return Entries in reading order, with titles and endings counted
 *     in their indices, or an empty list without comic pictures.
 */
internal fun Strip.comicEntries(): List<ComicEntry> = buildList {
    var first = 0
    for (chapter in chapters) {
        for ((i, block) in chapter.blocks.withIndex()) {
            if (block is ChapterBlock.Picture && block.isComic) {
                val idx = first + FIRST_CHAPTER_BLOCK_INDEX + i
                add(ComicEntry(idx, block.picture))
            }
        }
        first += chapter.itemCount
    }
}
