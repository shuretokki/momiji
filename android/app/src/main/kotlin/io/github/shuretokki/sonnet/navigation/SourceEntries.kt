package io.github.shuretokki.sonnet.navigation

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.BrowseCallbacks
import io.github.shuretokki.sonnet.BrowseScreen
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.SonnetApplication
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
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelLibrary
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.library.editAloud
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.library.record
import io.github.shuretokki.sonnet.novel.NovelCallbacks
import io.github.shuretokki.sonnet.novel.NovelScreen
import io.github.shuretokki.sonnet.novel.NovelState
import io.github.shuretokki.sonnet.novel.novelViewModel
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.reader.ReaderLinks
import io.github.shuretokki.sonnet.reader.ReaderScreen
import io.github.shuretokki.sonnet.reader.readerViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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
                PluginPreferences(app.sources, app.pluginLibrary)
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
    entry<NovelPage>(
        metadata = { mapOf(ROUTE_KEY to it) }
    ) { route ->
        val app = sonnetApp()
        val gateway = app.gateway(route.source)
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel {
            novelViewModel(route, plugins.find(route.source), gateway)
        }
        val loaded by model.state.collectAsStateWithLifecycle()
        val state = loaded.copy(record = rememberRecord(loaded))
        WithSourceIcon(plugins.find(route.source)) {
            NovelScreen(
                state,
                model,
                novelCallbacks(stack, state, app.novels)
            )
        }
    }
}

/** Follow what this phone keeps of one novel, and note a visit. */
@Composable
private fun rememberRecord(state: NovelState): NovelRecord? {
    val novels = sonnetApp().novels
    val shelf by novels.shelf.collectAsStateWithLifecycle(null)
    val key = NovelKey(state.route.source, state.route.path)
    val listed = state.chapters.size.takeIf {
        state.novel != null && state.totalPages == 1
    }
    LaunchedEffect(key, listed) {
        if (listed != null) novels.look(state.seed(), listed)
    }
    return shelf?.find(key)
}

private fun NovelState.seed() =
    route.copy(name = title, cover = cover).record(sourceName)

@Composable
private fun novelCallbacks(
    stack: NavBackStack<NavKey>,
    state: NovelState,
    novels: NovelLibrary
): NovelCallbacks {
    val scope = rememberCoroutineScope()
    val notices = sonnetApp().notices
    val seed = state.seed()
    val read = { place: ReadingPlace ->
        stack.open(ReadPage(seed.page(), place))
    }
    return NovelCallbacks(
        onBack = { val _ = stack.remove(state.route) },
        onRead = { read(ReadingPlace(it.path, it.name, state.page)) },
        onContinue = read,
        onSave = {
            val count = state.chapters.size
                .takeIf { state.totalPages == 1 && it > 0 }
            val _ = scope.launch {
                novels.editAloud(seed, notices) {
                    it.copy(
                        saved = !it.saved,
                        seenCount = count ?: it.seenCount
                    )
                }
            }
        }
    )
}

private fun EntryProviderScope<NavKey>.sourceEntry(
    stack: NavBackStack<NavKey>
) = entry<SourcePage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    val app = sonnetApp()
    val model = viewModel { sourceModel(app, route) }
    val state by model.state.collectAsStateWithLifecycle()
    WithSourceIcon(installedPlugins()?.find(route.source)) {
        SourceScreen(
            state,
            model,
            SourceCallbacks(
                onBack = { val _ = stack.remove(route) },
                onOpen = { stack.open(it.page(route.source)) },
                recovery = { SourceRecovery(app, route.source) }
            )
        )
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
    SearchScreen(
        state,
        SearchCallbacks(
            onSearch = model::search,
            onSource = { stack.open(it.page(state.term)) },
            onNovel = { key, link -> stack.open(link.page(key)) },
            onBack = { val _ = stack.remove(route) }
        )
    )
}

private fun sourceModel(
    app: SonnetApplication,
    route: SourcePage
): SourceViewModel {
    val key = route.source
    val src = app.gateway(key)
    return SourceViewModel(
        route.name,
        src,
        fetch = { q, page ->
            val fetch = suspend { src.use { it.links(q, page) } }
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
        first = SourceQuery(term = route.term)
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
        Button({ model.update(entry) }) {
            Text(stringResource(R.string.update))
        }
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
                    onSettings = { stack.open(ReaderSettingsPage) }
                )
            )
        }
    }
}
