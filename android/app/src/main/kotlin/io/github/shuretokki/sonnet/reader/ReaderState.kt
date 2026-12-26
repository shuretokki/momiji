package io.github.shuretokki.sonnet.reader

import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.navigation.ReadPage
import io.github.shuretokki.sonnet.novel.FIRST_CHAPTER_PAGE
import io.github.shuretokki.sonnet.novel.novelText
import io.github.shuretokki.sonnet.plugin.ChapterContent
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.plugin.picture
import kotlin.math.abs

internal data class ChapterList(
    val page: Int,
    val totalPages: Int = page,
    val chapters: List<ChapterLink> = emptyList()
)

internal data class ReaderProgress(
    val place: ReadingPlace? = null,
    val finished: Set<String> = emptySet()
)

/**
 * What a reading page shows.
 *
 * @property path Chapter that a person reads now.
 * @property opened First chapter of a scrolling strip.
 * @property later Chapters loaded below it.
 * @property from Place that was kept last, or null for a new novel.
 */
internal data class ReaderState(
    val sourceName: String,
    val path: String,
    val list: ChapterList,
    val listLoad: LoadState<ChapterList> = LoadState.Loading,
    val blocks: LoadState<List<ChapterBlock>> = LoadState.Loading,
    val settings: ReaderSettings? = null,
    val openPage: ChapterList = list,
    val start: ReadingPlace? = null,
    val novelName: String = "",
    val opened: String = path,
    val later: List<ReadyChapter> = emptyList(),
    val from: ReadingPlace? = null,
    val finished: Set<String> = emptySet(),
    val allowsChapterPrefetch: Boolean = true
) {
    private val idx = openPage.chapters.indexOfFirst { it.path == path }
    val title = titleOf(path)
    val chapterCount = openPage.chapters.size
    val waitingForChapterList =
        listLoad is LoadState.Loading && openPage.chapters.isEmpty()

    /** Place of this chapter in a full list, or null on paged lists. */
    val position =
        (idx + 1).takeIf { idx >= 0 && openPage.totalPages == 1 }

    /**
     * Older place that stays kept while a person tries a chapter far
     * from it, or null.
     */
    val resume = from?.takeIf {
        !it.sample && it.path != path && idx >= 0 && !isBeside(it)
    }

    /** Opened chapter and those that scrolled in after it. */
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

    fun titleOf(path: String) =
        openPage.chapters.find { it.path == path }?.name.orEmpty()
            .ifEmpty {
                start?.takeIf { it.path == path }?.name.orEmpty()
            }
            .ifEmpty {
                from?.takeIf { it.path == path }?.name.orEmpty()
            }

    /** Whether moving to another chapter keeps this one as read. */
    val leavesRead get() = resume == null && hasContent(path)

    /** Chapters with text above one in a scrolling strip. */
    fun above(path: String) = strip?.chapters.orEmpty()
        .takeWhile { it.path != path }
        .filter { it.blocks.isNotEmpty() }.map { it.path }.toSet()

    fun hasContent(path: String) = strip?.chapters?.any {
        it.path == path && it.blocks.isNotEmpty()
    } == true

    /** Chapter to load below a last loaded one, on this list page. */
    fun following(): ChapterLink? {
        val end = later.lastOrNull()?.path ?: opened
        val at = openPage.chapters.indexOfFirst { it.path == end }
        return if (at < 0) null else openPage.chapters.getOrNull(at + 1)
    }

    fun neighbour(step: Int): ChapterLink? =
        if (idx < 0) null else openPage.chapters.getOrNull(idx + step)

    fun canMove(step: Int): Boolean = neighbour(step) != null ||
        (idx >= 0 && openPage.page + step in 1..openPage.totalPages)
}

internal fun readerState(route: ReadPage, plugin: InstalledPlugin?) =
    ReaderState(
        (plugin?.name ?: route.novel.source.id).novelText(),
        route.place.path,
        ChapterList(route.place.listPage),
        start = route.place,
        novelName = route.novel.name,
        allowsChapterPrefetch = plugin?.allowsChapterPrefetch ?: true
    )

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
