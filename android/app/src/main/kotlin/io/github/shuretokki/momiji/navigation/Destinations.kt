package io.github.shuretokki.momiji.navigation

import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.library.ShelfKind
import io.github.shuretokki.momiji.routes.NovelPage
import kotlinx.serialization.Serializable

@Serializable
data object Home : NavKey

@Serializable
data object Browse : NavKey

/** Open installed catalogs and their health summaries from Browse. */
@Serializable
internal data object AllSources : NavKey

/**
 * Open known genres or titles with one genre label.
 *
 * @property name Selected source label, or null to show all genres.
 */
@Serializable
internal data class BrowseGenrePage(val name: String? = null) : NavKey

@Serializable
data object Library : NavKey

@Serializable
data object Settings : NavKey

@Serializable
data object AppearancePage : NavKey

@Serializable
data object ReaderSettingsPage : NavKey

@Serializable
data object PluginsPage : NavKey

@Serializable
data object Search : NavKey

/**
 * Open a full list from a Home or Library shelf.
 *
 * @property kind Shelf whose novels and title this page shows.
 */
@Serializable
internal data class ShelfPage(val kind: ShelfKind) : NavKey

/**
 * Open a chapter with saved context for resuming and finding neighbors.
 *
 * @property novel Novel and source to load chapters from.
 * @property place Starting chapter, list page, and scroll position.
 * @property resumeFromShelf If true, prefer saved shelf progress at startup.
 */
@Serializable
internal data class ReadPage(
    val novel: NovelPage,
    val place: ReadingPlace,
    val resumeFromShelf: Boolean = false
) : NavKey
