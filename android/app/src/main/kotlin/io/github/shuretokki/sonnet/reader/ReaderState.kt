package io.github.shuretokki.sonnet.reader

import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.plugin.ChapterContent
import io.github.shuretokki.sonnet.plugin.ChapterLink

internal data class ChapterList(
    val page: Int,
    val totalPages: Int = page,
    val chapters: List<ChapterLink> = emptyList()
)

internal data class ReaderState(
    val sourceName: String,
    val path: String,
    val list: ChapterList,
    val listLoad: LoadState<ChapterList> = LoadState.Loading,
    val blocks: LoadState<List<ChapterBlock>> = LoadState.Loading,
    val settings: ReaderSettings? = null,
    val openPage: ChapterList = list
) {
    private val idx = openPage.chapters.indexOfFirst { it.path == path }
    val title = openPage.chapters.getOrNull(idx)?.name.orEmpty()

    fun neighbour(step: Int): ChapterLink? =
        if (idx < 0) null else openPage.chapters.getOrNull(idx + step)

    fun canMove(step: Int): Boolean = neighbour(step) != null ||
        (idx >= 0 && openPage.page + step in 1..openPage.totalPages)
}

internal fun ChapterContent.blocks(
    imageUrl: (String) -> String?
): List<ChapterBlock> = when (this) {
    is ChapterContent.Text -> parseChapterText(html, imageUrl)

    is ChapterContent.Pictures ->
        urls.mapNotNull(imageUrl).map(ChapterBlock::Picture)
}

private val word = Regex("""[\p{L}\p{M}'’]+""")

/**
 * Find word starts that bold reading marks.
 *
 * @param text Paragraph to search.
 * @return First half of each word, rounded up.
 */
internal fun wordStarts(text: String): List<IntRange> =
    word.findAll(text).map {
        val start = it.range.first
        start..<start + (it.value.length + 1) / 2
    }.toList()
