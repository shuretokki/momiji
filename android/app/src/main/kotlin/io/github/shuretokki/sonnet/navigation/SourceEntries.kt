package io.github.shuretokki.sonnet.navigation

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.BrowseScreen
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.SonnetApplication
import io.github.shuretokki.sonnet.browse.PluginsScreen
import io.github.shuretokki.sonnet.browse.PluginsViewModel
import io.github.shuretokki.sonnet.browse.SourceCallbacks
import io.github.shuretokki.sonnet.browse.SourceScreen
import io.github.shuretokki.sonnet.browse.SourceViewModel
import io.github.shuretokki.sonnet.browse.health.CheckControls
import io.github.shuretokki.sonnet.browse.health.LastCheck
import io.github.shuretokki.sonnet.browse.links
import io.github.shuretokki.sonnet.browse.plainPopular
import io.github.shuretokki.sonnet.novel.NovelScreen
import io.github.shuretokki.sonnet.novel.novelViewModel
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.reader.ReaderScreen
import io.github.shuretokki.sonnet.reader.readerViewModel

internal fun EntryProviderScope<NavKey>.pluginEntries(
    stack: NavBackStack<NavKey>,
    bottomPadding: State<Dp>
) {
    entry<Browse> {
        BrowseScreen(
            installedPlugins() ?: return@entry,
            onOpen = { plugin ->
                val key = SourceKey(plugin.listUrl, plugin.id)
                stack.open(SourcePage(key, plugin.name))
            },
            onPlugins = { stack.open(PluginsPage) },
            bottomPadding = bottomPadding.value
        )
    }
    entry<PluginsPage> {
        val app = sonnetApp()
        val model = viewModel {
            PluginsViewModel(
                app.pluginLibrary,
                app.pluginStore.data,
                app.pluginHealth
            )
        }
        val state by model.state.collectAsStateWithLifecycle()
        val onBack = { val _ = stack.remove(PluginsPage) }
        PluginsScreen(state, model, onBack)
    }
}

internal fun EntryProviderScope<NavKey>.novelEntries(
    stack: NavBackStack<NavKey>
) {
    sourceEntry(stack)
    entry<NovelPage>(
        metadata = { mapOf(ROUTE_KEY to it) }
    ) { route ->
        val gateway = sonnetApp().gateway(route.source)
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel {
            novelViewModel(route, plugins.find(route.source), gateway)
        }
        val state by model.state.collectAsStateWithLifecycle()
        NovelScreen(
            state,
            model,
            onBack = { val _ = stack.remove(route) },
            onRead = {
                val path = it.path
                val key = route.source
                stack.open(ReadPage(key, route.path, path, state.page))
            }
        )
    }
}

private fun EntryProviderScope<NavKey>.sourceEntry(
    stack: NavBackStack<NavKey>
) = entry<SourcePage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    val app = sonnetApp()
    val model = viewModel { sourceModel(app, route) }
    val state by model.state.collectAsStateWithLifecycle()
    SourceScreen(
        state,
        model,
        SourceCallbacks(
            onBack = { val _ = stack.remove(route) },
            onOpen = { (name, path, cover) ->
                stack.open(NovelPage(route.source, path, name, cover))
            },
            recovery = { SourceRecovery(app, route.source) }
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
        }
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
            readerViewModel(route, plugins.find(route.source), app)
        }
        val state by model.state.collectAsStateWithLifecycle()
        ReaderScreen(state, model, { val _ = stack.remove(route) })
    }
}

private fun PluginStore.find(key: SourceKey) =
    installed.find { it.listUrl == key.listUrl && it.id == key.id }

@Composable
private fun installedPlugins() = sonnetApp().pluginStore.data
    .collectAsStateWithLifecycle(null).value

@Composable
@ReadOnlyComposable
private fun sonnetApp() =
    LocalContext.current.applicationContext as SonnetApplication
