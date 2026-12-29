package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.content.FIRST_CHAPTER_PAGE
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterContent
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.PluginSite
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.reader.comic.ComicSize
import io.github.shuretokki.momiji.source.LoadState
import kotlin.math.abs

/**
 * Track visible content, navigation, and saved reading progress.
 */
internal data class ReaderState(
    val sourceName: String,
    /** Identify a chapter at a reader's current position. */
    val path: ChapterPath,
    val list: ChapterList,
    val listLoad: LoadState<ChapterList> = LoadState.Loading,
    val blocks: LoadState<List<ChapterBlock>> = LoadState.Loading,
    val settings: ReaderSettings? = null,
    val openPage: ChapterList = list,
    val start: ReadingPlace? = null,
    val novelName: String = "",
    /** Identify a first chapter of this scrolling strip. */
    val opened: ChapterPath = path,
    /** List chapters loaded below a first chapter. */
    val later: List<ReadyChapter> = emptyList(),
    /** Keep a last saved place, or null when no place is available. */
    val from: ReadingPlace? = null,
    val finished: Set<ChapterPath> = emptySet(),
    val allowsChapterPrefetch: Boolean = true,
    /** If shelf progress is missing, use route position. */
    val resumeFromShelf: Boolean = false
) {
    private val idx = openPage.chapters.indexOfFirst { it.path == path }
    val title = titleOf(path)
    val chapterCount = openPage.chapters.size
    val waitingForChapterList =
        listLoad is LoadState.Loading && openPage.chapters.isEmpty()

    /**
     * Give a one-based position, or null if absent or on a paged list.
     */
    val position =
        (idx + 1).takeIf { idx >= 0 && openPage.totalPages == 1 }

    /**
     * Older place that stays kept while a person tries a chapter far
     * from it, or null.
     */
    val resume = from?.takeIf {
        !it.sample && it.path != path && idx >= 0 && !isBeside(it)
    }

    /** Group loaded chapters, or give null until content is ready. */
    val strip = (blocks as? LoadState.Ready)?.let {
        Strip(
            listOf(ReadyChapter(opened, titleOf(opened), it.value)) +
                later
        )
    }

    /** Ways on from a last loaded chapter. */
    val ways: Ways
        get() {
            val end = later.lastOrNull()?.path ?: opened
            val at = openPage.chapters.indexOfFirst { it.path == end }
            val next = openPage.chapters.getOrNull(at + 1)?.name
            val more = openPage.page < openPage.totalPages
            return Ways(
                next?.takeIf { at >= 0 }
                    ?: "".takeIf { at >= 0 && more },
                canMove(-1)
            )
        }

    /** Whether moving to another chapter keeps this one as read. */
    val leavesRead get() = resume == null && hasContent(path)

    private fun isBeside(old: ReadingPlace): Boolean {
        val at = openPage.chapters.indexOfFirst { it.path == old.path }
        if (at >= 0) return abs(at - idx) <= 1
        return when (old.listPage - openPage.page) {
            -1 -> idx == 0

            1 -> idx == openPage.chapters.lastIndex

            // a source dropped that old chapter.
            0 -> true

            else -> false
        }
    }

    /**
     * Describe a position for reopening this chapter later.
     *
     * @param item Zero-based index within this chapter.
     * @param offsetPx Scroll offset into that item in pixels.
     * @param finished Whether reading reached this chapter's end.
     * @return Reading place marked as a sample if unfinished, without
     *     prior non-sample progress, and outside a known first chapter.
     */
    fun placeAt(item: Int, offsetPx: Int, finished: Boolean) =
        ReadingPlace(
            path,
            title,
            start?.takeIf { idx < 0 && it.path == path }?.listPage
                ?: openPage.page,
            item,
            offsetPx,
            sample = !finished && from?.sample != false &&
                !(openPage.page == FIRST_CHAPTER_PAGE && idx == 0)
        )

    /**
     * Look up a chapter title from its open list page or saved places.
     *
     * @param path Chapter whose title to find.
     * @return First nonempty title found, or empty text if none exists.
     */
    fun titleOf(path: ChapterPath) =
        openPage.chapters.find { it.path == path }?.name.orEmpty()
            .ifEmpty {
                start?.takeIf { it.path == path }?.name.orEmpty()
            }
            .ifEmpty {
                from?.takeIf { it.path == path }?.name.orEmpty()
            }

    /**
     * Find loaded chapters that qualify as read above a reading place.
     *
     * @param path Chapter that ends this search. If absent from this
     *     strip, all loaded chapters qualify for consideration.
     * @param sizes Known dimensions by source picture.
     * @return Paths with content and known sizes for every comic
     *     picture, or an empty set if no chapter qualifies.
     */
    fun chaptersToFinishAbove(
        path: ChapterPath,
        sizes: Map<SourcePicture, ComicSize>
    ) = strip?.chapters.orEmpty()
        .takeWhile { it.path != path }
        .filter {
            it.blocks.isNotEmpty() && it.hasAllComicSizes(sizes)
        }
        .map { it.path }.toSet()

    /**
     * Check whether a chapter contributes content to this strip.
     *
     * @param path Chapter to find among loaded chapters.
     * @return True if this chapter has at least one loaded block.
     */
    fun hasContent(path: ChapterPath) = strip?.chapters?.any {
        it.path == path && it.blocks.isNotEmpty()
    } == true

    /**
     * Find a chapter to append below a final loaded chapter.
     *
     * @return Next link on this open list page, or null if either link
     *     is absent from this page.
     */
    fun following(): ChapterLink? {
        val end = later.lastOrNull()?.path ?: opened
        val at = openPage.chapters.indexOfFirst { it.path == end }
        return if (at < 0) null else openPage.chapters.getOrNull(at + 1)
    }

    /**
     * Find a chapter relative to this chapter on its open list page.
     *
     * @param step Index offset, negative toward earlier chapters.
     * @return Link at that offset, or null if either index is absent
     *     from this page.
     */
    fun neighbour(step: Int): ChapterLink? =
        if (idx < 0) null else openPage.chapters.getOrNull(idx + step)

    /**
     * Check whether navigation can stay on this page or load another.
     *
     * @param step Signed chapter offset, also used as a page offset
     *     when no chapter exists at that offset on this page.
     * @return True if either destination exists in this chapter list.
     */
    fun canMove(step: Int): Boolean = neighbour(step) != null ||
        (idx >= 0 && openPage.page + step in 1..openPage.totalPages)
}

internal data class ChapterList(
    val page: Int,
    val totalPages: Int = page,
    val chapters: List<ChapterLink> = emptyList()
)

internal data class ReaderProgress(
    val place: ReadingPlace? = null,
    val finished: Set<ChapterPath> = emptySet()
)

/**
 * Prepare reader blocks from chapter HTML or a list of comic pictures.
 *
 * @param key Source identity to attach to pictures.
 * @param path Chapter address used to resolve relative picture links.
 * @param site Plugin site used to resolve links, or null if unknown.
 * @return Blocks in reading order, possibly empty when no content
 *     survives parsing or no pictures are supplied.
 */
internal fun ChapterContent.blocks(
    key: SourceKey,
    path: ChapterPath,
    site: PluginSite?
): List<ChapterBlock> = when (this) {
    is ChapterContent.Text -> parseChapterText(html) {
        chapterPictureAddress(it, path, site).picture(key)
    }

    is ChapterContent.Pictures -> urls.map {
        ChapterBlock.Picture(SourcePicture(it, key), isComic = true)
    }
}

private val word = Regex("""[\p{L}\p{M}'’]+""")

/**
 * Find ranges to bold at word starts in a paragraph.
 *
 * @param text Paragraph to search.
 * @return Zero-based character ranges for each first half, rounded
 *     up, or an empty list when no word matches.
 */
internal fun wordStarts(text: String): List<IntRange> =
    word.findAll(text).map {
        val start = it.range.first
        start..<start + (it.value.length + 1) / 2
    }.toList()
