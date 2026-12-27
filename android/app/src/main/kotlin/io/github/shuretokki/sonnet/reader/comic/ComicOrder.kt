package io.github.shuretokki.sonnet.reader.comic

import io.github.shuretokki.sonnet.reader.ChapterBlock
import io.github.shuretokki.sonnet.reader.FIRST_CHAPTER_BLOCK_INDEX
import io.github.shuretokki.sonnet.reader.ReadyChapter
import io.github.shuretokki.sonnet.reader.Strip

private const val PICTURES_AHEAD = 4
private const val METERED_PICTURES_AHEAD = 2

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

internal fun Strip.endingPictureIndex(): Int? =
    chapters.last().takeIf { it.isComic }?.let {
        chapters.sumOf(ReadyChapter::itemCount) - 2
    }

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
