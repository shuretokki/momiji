package io.github.shuretokki.sonnet.reader

import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.plugin.ChapterContent
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.plugin.picture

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
    val openPage: ChapterList = list,
    val start: ReadingPlace? = null
) {
    private val idx = openPage.chapters.indexOfFirst { it.path == path }
    val title = openPage.chapters.getOrNull(idx)?.name.orEmpty()

    fun neighbour(step: Int): ChapterLink? =
        if (idx < 0) null else openPage.chapters.getOrNull(idx + step)

    fun canMove(step: Int): Boolean = neighbour(step) != null ||
        (idx >= 0 && openPage.page + step in 1..openPage.totalPages)
}

internal fun ChapterContent.blocks(
    key: SourceKey,
    path: String,
    site: String?
): List<ChapterBlock> = when (this) {
    is ChapterContent.Text -> parseChapterText(html) {
        chapterPictureAddress(it, path, site).picture(key)
    }

    is ChapterContent.Pictures -> urls.map {
        ChapterBlock.Picture(SourcePicture(it, key))
    }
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
