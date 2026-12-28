package io.github.shuretokki.momiji.browse.search

import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.ShelfCallbacks
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.source.FirstStep

internal class SearchCallbacks(
    val shelf: ShelfCallbacks,
    val onSource: (InstalledPlugin) -> Unit,
    val onPeek: (NovelPage) -> Unit,
    val onPlugins: () -> Unit,
    val onSettings: () -> Unit
)

/**
 * Connect search input to query and history updates.
 *
 * @property onSubmit Action that starts a search for submitted text.
 * @property onEdit Action that receives each change to search text.
 * @property onEditRecent Action that applies a change to saved history.
 * @property onBack Action to leave search, or null to omit Back
 *     handling.
 */
internal class SearchActions(
    val onSubmit: (String) -> Unit,
    val onEdit: (String) -> Unit,
    val onEditRecent: ((RecentSearches) -> RecentSearches) -> Unit,
    val onBack: (() -> Unit)?
)

internal data class SearchTabState(
    val remote: SearchState,
    val shelf: NovelShelf,
    val recent: RecentSearches,
    val step: FirstStep?
)
