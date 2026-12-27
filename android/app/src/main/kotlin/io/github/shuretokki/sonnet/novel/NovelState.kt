package io.github.shuretokki.sonnet.novel

import io.github.shuretokki.sonnet.content.FIRST_CHAPTER_PAGE
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.sourceui.LoadState

/** @property record What this phone keeps of this novel, or null. */
internal data class NovelState(
    val route: NovelPage,
    val sourceName: String,
    val website: String?,
    val novel: SourceNovel? = null,
    val load: LoadState<Unit> = LoadState.Loading,
    val page: Int = FIRST_CHAPTER_PAGE,
    val chapters: List<ChapterLink> = emptyList(),
    val record: NovelRecord? = null
) {
    val title get() = novel?.name?.ifBlank { route.name } ?: route.name
    val cover get() = novel?.cover ?: route.cover
    val totalPages get() = novel?.totalPages?.coerceAtLeast(1) ?: 1
    val firstChapter get() = novel?.chapters?.firstOrNull()

    /** Whether nothing about this novel has arrived yet. */
    val waiting get() = novel == null && load is LoadState.Loading

    // a first chapter can come from another list page.
    fun pageOf(chapter: ChapterLink) =
        if (chapter in chapters) page else FIRST_CHAPTER_PAGE
}

internal fun SourceNovel.genreNames(): List<String> =
    genres.orEmpty().split(',').map(String::trim)
        .filter(String::isNotEmpty).distinct()
