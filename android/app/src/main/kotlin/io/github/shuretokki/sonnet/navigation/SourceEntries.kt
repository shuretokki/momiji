package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.SonnetApplication
import io.github.shuretokki.sonnet.browse.AuthorNovels
import io.github.shuretokki.sonnet.browse.BrowseCallbacks
import io.github.shuretokki.sonnet.browse.BrowseScreen
import io.github.shuretokki.sonnet.browse.PluginPreferences
import io.github.shuretokki.sonnet.browse.PluginsScreen
import io.github.shuretokki.sonnet.browse.PluginsViewModel
import io.github.shuretokki.sonnet.browse.SourceCallbacks
import io.github.shuretokki.sonnet.browse.SourceQuery
import io.github.shuretokki.sonnet.browse.SourceScreen
import io.github.shuretokki.sonnet.browse.SourceViewModel
import io.github.shuretokki.sonnet.browse.health.CheckControls
import io.github.shuretokki.sonnet.browse.health.LastCheck
import io.github.shuretokki.sonnet.browse.links
import io.github.shuretokki.sonnet.browse.plainPopular
import io.github.shuretokki.sonnet.browse.search.SearchCallbacks
import io.github.shuretokki.sonnet.browse.search.SearchScreen
import io.github.shuretokki.sonnet.browse.search.SearchViewModel
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.reader.ReaderLinks
import io.github.shuretokki.sonnet.reader.ReaderScreen
import io.github.shuretokki.sonnet.reader.readerViewModel
import kotlinx.coroutines.flow.first

internal fun EntryProviderScope<NavKey>.pluginEntries(
    stack: NavBackStack<NavKey>,
    bottomPadding: State<Dp>
) {
    entry<Browse> {
        BrowseScreen(
            installedPlugins() ?: return@entry,
            BrowseCallbacks(
                onOpen = { plugin -> stack.open(plugin.page()) },
                onSearch = { term -> stack.open(SearchPage(term)) },
                onPlugins = { stack.open(PluginsPage) }
            ),
            bottomPadding = bottomPadding.value
        )
    }
    entry<PluginsPage> {
        val app = sonnetApp()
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
        val onBack = { val _ = stack.remove(PluginsPage) }
        PluginsScreen(
            state,
            model,
            onBack,
            { plugin -> stack.open(plugin.page()) }
        )
    }
}

internal fun EntryProviderScope<NavKey>.novelEntries(
    stack: NavBackStack<NavKey>
) {
    sourceEntry(stack)
    searchEntry(stack)
    novelEntry(stack)
}

private fun EntryProviderScope<NavKey>.sourceEntry(
    stack: NavBackStack<NavKey>
) = entry<SourcePage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    val app = sonnetApp()
    val model = viewModel { sourceModel(app, route) }
    val state by model.state.collectAsStateWithLifecycle()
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
                )
            )
        }
    }
}

private fun EntryProviderScope<NavKey>.searchEntry(
    stack: NavBackStack<NavKey>
) = entry<SearchPage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    val app = sonnetApp()
    val model = viewModel {
        SearchViewModel(
            route.term,
            { app.pluginStore.data.first().installed },
            { p, term ->
                val src = app.gateway(SourceKey(p.listUrl, p.id))
                src.use { it.search(term, page = 1) }
            }
        )
    }
    val state by model.state.collectAsStateWithLifecycle()
    WithQuickLook(stack) { peek ->
        SearchScreen(
            state,
            SearchCallbacks(
                onSearch = model::search,
                onSource = { stack.open(it.page(state.term)) },
                onNovel = { key, link -> stack.open(link.page(key)) },
                onPeek = { key, link -> peek(link.page(key)) },
                onBack = { val _ = stack.remove(route) }
            )
        )
    }
}

private fun sourceModel(
    app: SonnetApplication,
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
    app: SonnetApplication,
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
    val entry = row.latest
    if (row.hasUpdate && entry != null) {
        SonnetButton(
            stringResource(R.string.update),
            { model.update(entry) }
        )
    }
}

internal fun EntryProviderScope<NavKey>.readerEntry(
    stack: NavBackStack<NavKey>
) {
    entry<ReadPage>(
        metadata = { mapOf(ROUTE_KEY to it) }
    ) { route ->
        val app = sonnetApp()
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel {
            readerViewModel(
                route,
                plugins.find(route.novel.source),
                app
            )
        }
        val state by model.state.collectAsStateWithLifecycle()
        WithSourceIcon(plugins.find(route.novel.source)) {
            ReaderScreen(
                state,
                model,
                ReaderLinks(
                    onBack = { val _ = stack.remove(route) },
                    onSettings = { stack.open(ReaderSettingsPage) },
                    onNovel = { stack.leaveFor(route) }
                )
            )
        }
    }
}

/** Close a reader and show its novel page, once, behind it. */
private fun NavBackStack<NavKey>.leaveFor(reader: ReadPage) {
    val novel = reader.novel
    val _ = remove(reader)
    val below = last() as? NovelPage
    if (below?.source != novel.source || below.path != novel.path) {
        open(novel)
    }
}
