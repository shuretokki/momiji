package io.github.shuretokki.momiji.navigation

import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.datastore.core.DataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.browse.search.RecentSearches
import io.github.shuretokki.momiji.browse.search.SearchActions
import io.github.shuretokki.momiji.browse.search.SearchCallbacks
import io.github.shuretokki.momiji.browse.search.SearchScreen
import io.github.shuretokki.momiji.browse.search.SearchTabState
import io.github.shuretokki.momiji.browse.search.SearchViewModel
import io.github.shuretokki.momiji.browse.search.recentSearches
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.plugin.pluginStore
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.routes.page
import io.github.shuretokki.momiji.runtime.MomijiApplication
import io.github.shuretokki.momiji.source.firstStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Register a search tab that keeps recent terms and previews novels.
 *
 * @param stack Back stack for leaving Search and opening result links.
 * @param frame Live tab padding and scroll-to-top events.
 * @param scope Scope for saving terms after a reader leaves Search.
 */
internal fun EntryProviderScope<NavKey>.searchEntry(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>,
    scope: CoroutineScope
) = entry<Search>(metadata = { mapOf(ROUTE_KEY to it) }) {
    val app = momijiApp()
    val plugins = installedPlugins() ?: return@entry
    val model = viewModel { searchModel(app) }
    val state by model.state.collectAsStateWithLifecycle()
    val store = app.recentSearches
    val recent by store.data
        .collectAsStateWithLifecycle(RecentSearches())
    val step = plugins.firstStep()
    WithShelf(stack) { shelf, rows ->
        WithQuickLook(stack) { peek ->
            SearchScreen(
                SearchTabState(state, shelf, recent, step),
                SearchCallbacks(
                    rows,
                    { stack.open(it.page(state.term)) },
                    peek,
                    { stack.open(PluginsPage) },
                    { stack.open(Settings) }
                ),
                searchActions(stack, model, store, scope),
                frame.value
            )
        }
    }
}

private fun searchModel(app: MomijiApplication) = SearchViewModel(
    "",
    { app.pluginStore.data.first().installed },
    { p, term ->
        app.gateway(p.source).use { it.search(term, page = 1) }
    }
)

private fun searchActions(
    stack: NavBackStack<NavKey>,
    model: SearchViewModel,
    store: DataStore<RecentSearches>,
    scope: CoroutineScope
): SearchActions {
    val save: ((RecentSearches) -> RecentSearches) -> Unit = { edit ->
        val _ = scope.launch { val _ = store.updateData(edit) }
    }
    val back: () -> Unit = { val _ = stack.remove(Search) }
    return SearchActions(
        { term ->
            model.search(term)
            if (term.isNotBlank()) save { it.record(term) }
        },
        model::edit,
        save,
        back.takeIf { stack.last() == Search }
    )
}
