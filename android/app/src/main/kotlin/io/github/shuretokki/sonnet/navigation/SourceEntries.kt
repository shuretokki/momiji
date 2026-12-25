package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.BrowseScreen
import io.github.shuretokki.sonnet.SonnetApplication
import io.github.shuretokki.sonnet.browse.PluginsScreen
import io.github.shuretokki.sonnet.browse.PluginsViewModel
import io.github.shuretokki.sonnet.browse.SourceScreen
import io.github.shuretokki.sonnet.browse.SourceViewModel
import io.github.shuretokki.sonnet.novel.NovelScreen
import io.github.shuretokki.sonnet.novel.novelViewModel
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
            PluginsViewModel(app.pluginLibrary, app.pluginStore.data)
        }
        val state by model.state.collectAsStateWithLifecycle()
        val onBack = { val _ = stack.remove(PluginsPage) }
        PluginsScreen(state, model, onBack)
    }
}

internal fun EntryProviderScope<NavKey>.novelEntries(
    stack: NavBackStack<NavKey>
) {
    entry<SourcePage> { route ->
        val gateway = sonnetApp().gateway(route.source)
        val model = viewModel { SourceViewModel(route.name, gateway) }
        val state by model.state.collectAsStateWithLifecycle()
        SourceScreen(
            state,
            model,
            onBack = { val _ = stack.remove(route) },
            onOpen = { (name, path, cover) ->
                stack.open(NovelPage(route.source, path, name, cover))
            }
        )
    }
    entry<NovelPage> { route ->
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

internal fun EntryProviderScope<NavKey>.readerEntry(
    stack: NavBackStack<NavKey>
) {
    entry<ReadPage> { route ->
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
