package io.github.shuretokki.momiji.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.browse.AuthorNovels
import io.github.shuretokki.momiji.browse.BrowseCallbacks
import io.github.shuretokki.momiji.browse.BrowseScreen
import io.github.shuretokki.momiji.browse.BrowseSources
import io.github.shuretokki.momiji.browse.BrowseState
import io.github.shuretokki.momiji.browse.CheckControls
import io.github.shuretokki.momiji.browse.GenreActions
import io.github.shuretokki.momiji.browse.GenreGroups
import io.github.shuretokki.momiji.browse.GenrePage
import io.github.shuretokki.momiji.browse.LastCheck
import io.github.shuretokki.momiji.browse.PluginPreferences
import io.github.shuretokki.momiji.browse.PluginsScreen
import io.github.shuretokki.momiji.browse.PluginsViewModel
import io.github.shuretokki.momiji.browse.SourceCallbacks
import io.github.shuretokki.momiji.browse.SourceQuery
import io.github.shuretokki.momiji.browse.SourceScreen
import io.github.shuretokki.momiji.browse.SourceViewModel
import io.github.shuretokki.momiji.browse.browseGenres
import io.github.shuretokki.momiji.browse.links
import io.github.shuretokki.momiji.browse.plainPopular
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.home.HomeCache
import io.github.shuretokki.momiji.home.homeCache
import io.github.shuretokki.momiji.home.homeCacheState
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.plugin.HealthOutcome
import io.github.shuretokki.momiji.plugin.HealthStep
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.pluginStore
import io.github.shuretokki.momiji.routes.SourcePage
import io.github.shuretokki.momiji.routes.page
import io.github.shuretokki.momiji.runtime.MomijiApplication

/**
 * Register Browse and plugin management with links to source pages.
 *
 * @param stack Back stack for opening sources and leaving management.
 * @param frame Live tab layout for Browse, including bottom padding.
 */
internal fun EntryProviderScope<NavKey>.pluginEntries(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>
) {
    browseEntries(stack, frame)
    entry<PluginsPage> {
        val app = momijiApp()
        val model = viewModel {
            PluginsViewModel(
                app.pluginLibrary,
                app.pluginStore.data,
                app.pluginHealth,
                PluginPreferences(app.sources, app.pluginLibrary),
                app.notices
            )
        }
        val state by model.state.collectAsStateWithLifecycle()
        PluginsScreen(
            state,
            model,
            { val _ = stack.remove(PluginsPage) },
            { plugin -> stack.open(plugin.page()) }
        )
    }
}

private fun EntryProviderScope<NavKey>.browseEntries(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>
) {
    entry<Browse> { _ ->
        val store = installedPlugins() ?: return@entry
        val news by momijiApp().pluginUpdates.updates
            .collectAsStateWithLifecycle(emptyList())
        BrowseScreen(
            BrowseState(store, knownGenres(store), news.size),
            BrowseCallbacks(
                onSearch = { stack.open(Search) },
                onSources = { stack.open(AllSources) },
                onSettings = { stack.open(Settings) },
                onPlugins = { stack.open(PluginsPage) },
                onAllGenres = { stack.open(BrowseGenrePage()) },
                onGenre = { stack.open(BrowseGenrePage(it)) }
            ),
            frame = frame.value
        )
    }
    entry<AllSources> { _ ->
        BrowseSources(
            installedPlugins() ?: return@entry,
            { stack.open(it.page()) },
            { stack.open(PluginsPage) },
            { val _ = stack.remove(AllSources) }
        )
    }
    entry<BrowseGenrePage> { route ->
        val store = installedPlugins() ?: return@entry
        GenrePage(
            knownGenres(store),
            route.name,
            GenreActions(
                { stack.open(BrowseGenrePage(it)) },
                { stack.open(it.page().copy(kind = it.kind)) },
                { stack.open(AllSources) }
            )
        ) { val _ = stack.remove(route) }
    }
}

@Composable
private fun knownGenres(plugins: PluginStore): GenreGroups {
    val app = momijiApp()
    val flow = remember(app) { app.homeCache.homeCacheState }
    val cache by flow.collectAsStateWithLifecycle(HomeCache())
    val shelf by app.novels.shelf
        .collectAsStateWithLifecycle(NovelShelf())
    return remember(plugins, shelf, cache) {
        val links = cache.popular.associate { row ->
            row.source to row.novels
        }
        val tags = cache.genres.associate { it.key to it.genres }
        GenreGroups(browseGenres(plugins, shelf, links, tags))
    }
}

/**
 * Register source catalogs and full novel pages in one provider.
 *
 * @param stack Back stack for source links, novel pages, and Back.
 * @param appearance Display preferences for expanded covers.
 */
internal fun EntryProviderScope<NavKey>.novelEntries(
    stack: NavBackStack<NavKey>,
    appearance: State<Appearance>
) {
    sourceEntry(stack)
    novelEntry(stack, appearance)
}

private fun EntryProviderScope<NavKey>.sourceEntry(
    stack: NavBackStack<NavKey>
) = entry<SourcePage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    val app = momijiApp()
    val model = viewModel { sourceModel(app, route) }
    val state by model.state.collectAsStateWithLifecycle()
    val shelf by app.novels.shelf.collectAsStateWithLifecycle(
        NovelShelf()
    )
    WithQuickLook(stack) { peek ->
        WithSourceIcon(installedPlugins()?.find(route.source)) {
            SourceScreen(
                state,
                model,
                SourceCallbacks(
                    onBack = { val _ = stack.remove(route) },
                    onOpen = { stack.open(it.page(route.source)) },
                    onPeek = { peek(it.page(route.source)) },
                    recovery = { SourceRecovery(app, route.source) }
                ),
                shelf
            )
        }
    }
}

private fun sourceModel(
    app: MomijiApplication,
    route: SourcePage
): SourceViewModel {
    val key = route.source
    val src = app.gateway(key)
    val author = route.author.takeIf(String::isNotEmpty)
        ?.let(::AuthorNovels)
    return SourceViewModel(
        route.name,
        src,
        fetch = { q, page ->
            val fetch = suspend {
                src.use {
                    author?.links(it, page) ?: it.links(q, page)
                }
            }
            if (page == 1 && q.plainPopular) {
                app.pluginHealth.observeLoad(
                    key,
                    HealthStep.Popular,
                    fetch
                ) { links ->
                    if (links.isEmpty()) {
                        HealthOutcome.Broken
                    } else {
                        HealthOutcome.Working
                    }
                }
            } else {
                fetch()
            }
        },
        first = SourceQuery(term = route.term, author = route.author)
    )
}

@Composable
private fun SourceRecovery(
    app: MomijiApplication,
    key: SourceKey,
    model: PluginsViewModel = viewModel {
        PluginsViewModel(
            app.pluginLibrary,
            app.pluginStore.data,
            app.pluginHealth,
            PluginPreferences(app.sources, app.pluginLibrary),
            app.notices,
            key.listUrl
        )
    }
) {
    val state by model.state.collectAsStateWithLifecycle()
    val row = state.installed.find {
        it.plugin.id == key.id && it.plugin.listUrl == key.listUrl
    } ?: return
    LastCheck(row.plugin.health)
    CheckControls(
        state.status,
        R.string.health_check,
        { model.check(listOf(row.plugin)) },
        model::cancelCheck
    )
    FoldRow(row.latest.takeIf { row.hasUpdate }) { entry ->
        MomijiButton(
            stringResource(R.string.update),
            { model.update(entry) }
        )
    }
}
