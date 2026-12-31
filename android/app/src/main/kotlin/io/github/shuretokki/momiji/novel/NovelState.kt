package io.github.shuretokki.momiji.novel

import io.github.shuretokki.momiji.appearance.CoverQuality
import io.github.shuretokki.momiji.content.FIRST_CHAPTER_PAGE
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.source.LoadState

internal data class NovelState(
    val route: NovelPage,
    val sourceName: String,
    val website: String?,
    val novel: SourceNovel? = null,
    val load: LoadState<Unit> = LoadState.Loading,
    val page: Int = FIRST_CHAPTER_PAGE,
    val chapters: List<ChapterLink> = emptyList(),
    /** Local library record, or null when this device has none. */
    val record: NovelRecord? = null,
    val sourceKind: TitleKind = TitleKind.Novel,
    val coverQuality: CoverQuality = CoverQuality.Auto
) {
    val title get() = novel?.name?.ifBlank { route.name } ?: route.name
    val kind get() = novel?.kind ?: route.kind ?: record?.knownKind
        ?: sourceKind
    val cover get() = novel?.cover ?: route.cover
    val totalPages get() = novel?.totalPages?.coerceAtLeast(1) ?: 1
    val firstChapter get() = novel?.chapters?.firstOrNull()

    /** Whether initial details are loading without a novel result. */
    val waiting get() = novel == null && load is LoadState.Loading

    /**
     * Choose which chapter page to pass to a reader.
     *
     * A first chapter can come from another list page.
     *
     * @param chapter Chapter link a reader wants to open.
     * @return One-based number of a selected page that contains this
     *     link, or [FIRST_CHAPTER_PAGE] if this link is absent.
     */
    fun pageOf(chapter: ChapterLink) =
        if (chapter in chapters) page else FIRST_CHAPTER_PAGE
}

/**
 * Read comma-separated genres as labels for display.
 *
 * @return Unique nonblank names in source order, or an empty list
 *     if there are no names.
 */
internal fun SourceNovel.genreNames(): List<String> =
    genres.orEmpty().split(',').map(String::trim)
        .filter(String::isNotEmpty).distinct()
