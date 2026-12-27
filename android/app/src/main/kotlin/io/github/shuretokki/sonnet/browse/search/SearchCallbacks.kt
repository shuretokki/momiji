package io.github.shuretokki.sonnet.browse.search

import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.sourceui.FirstStep

internal class SearchCallbacks(
    val shelf: ShelfCallbacks,
    val onSource: (InstalledPlugin) -> Unit,
    val onPeek: (NovelPage) -> Unit,
    val onPlugins: () -> Unit,
    val onSettings: () -> Unit
)

internal class SearchActions(
    val onSubmit: (String) -> Unit,
    val onEdit: (String) -> Unit,
    val onEditRecent: ((RecentSearches) -> RecentSearches) -> Unit,
    val onBack: (() -> Unit)?
)

internal class SearchTabState(
    val remote: SearchState,
    val shelf: NovelShelf,
    val recent: RecentSearches,
    val step: FirstStep?
)
