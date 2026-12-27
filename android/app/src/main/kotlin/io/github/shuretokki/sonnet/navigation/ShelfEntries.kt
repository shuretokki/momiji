package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.design.TabFrame
import io.github.shuretokki.sonnet.home.HomeCallbacks
import io.github.shuretokki.sonnet.home.HomeScreen
import io.github.shuretokki.sonnet.home.HomeState
import io.github.shuretokki.sonnet.home.HomeViewModel
import io.github.shuretokki.sonnet.home.homeSources
import io.github.shuretokki.sonnet.home.suggest
import io.github.shuretokki.sonnet.library.LibraryActions
import io.github.shuretokki.sonnet.library.LibraryScreen
import io.github.shuretokki.sonnet.library.NovelDetails
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.RecordSheet
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfListScreen
import io.github.shuretokki.sonnet.library.details
import io.github.shuretokki.sonnet.library.editAloud
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore
import io.github.shuretokki.sonnet.routes.page
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import io.github.shuretokki.sonnet.sourceui.LoadState
import io.github.shuretokki.sonnet.sourceui.firstStep
import io.github.shuretokki.sonnet.sourceui.loadState
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal fun EntryProviderScope<NavKey>.shelfEntries(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>,
    onBrowse: () -> Unit
) {
    entry<Home>(metadata = { mapOf(ROUTE_KEY to it) }) {
        val app = sonnetApp()
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel { homeModel(app) }
        val offers by model.offers.collectAsStateWithLifecycle()
        val updates = pluginUpdates(plugins)
        LaunchedEffect(Unit) { model.refresh() }
        WithShelf(stack) { shelf, callbacks ->
            val today = app.novels.today()
            val picks = remember(offers.popular, shelf, today) {
                suggest(offers.popular, shelf, today)
            }
            WithQuickLook(stack) { peek ->
                HomeScreen(
                    HomeState(
                        shelf,
                        picks,
                        today,
                        plugins.firstStep(),
                        offers,
                        updates
                    ),
                    HomeCallbacks(
                        callbacks,
                        onSource = { stack.open(it.page()) },
                        onPeek = peek,
                        onPlugins = { stack.open(PluginsPage) },
                        onRetry = model::retry,
                        onSettings = { stack.open(Settings) }
                    ),
                    frame = frame.value
                )
            }
        }
    }
    libraryEntries(stack, frame, onBrowse)
}

private fun EntryProviderScope<NavKey>.libraryEntries(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>,
    onBrowse: () -> Unit
) {
    entry<Library>(metadata = { mapOf(ROUTE_KEY to it) }) {
        val today = sonnetApp().novels.today()
        WithShelf(stack) { shelf, callbacks ->
            LibraryScreen(
                shelf,
                today,
                callbacks,
                LibraryActions(onBrowse) { stack.open(Settings) },
                frame = frame.value
            )
        }
    }
    entry<ShelfPage>(
        metadata = { mapOf(ROUTE_KEY to it) }
    ) { route ->
        val today = sonnetApp().novels.today()
        WithShelf(stack) { shelf, callbacks ->
            ShelfListScreen(route.kind, shelf, today, callbacks) {
                val _ = stack.remove(route)
            }
        }
    }
}

/** Look for newer plugins, and list them. */
@Composable
private fun pluginUpdates(store: PluginStore): List<InstalledPlugin> {
    val news = sonnetApp().pluginUpdates
    LaunchedEffect(store.installed.map { it.listUrl }.toSet()) {
        news.refresh()
    }
    return news.updates.collectAsStateWithLifecycle(emptyList()).value
}

private fun homeModel(app: SonnetApplication) = HomeViewModel(
    combine(app.pluginStore.data, app.novels.shelf) { store, shelf ->
        homeSources(store.installed, shelf, app.novels.today())
    },
    popular = { p ->
        app.gateway(SourceKey(p.listUrl, p.id)).use {
            it.popular(1, latest = false)
        }
    },
    checkNovels = { app.novels.check(app::fetchNovelDetails) }
)

private suspend fun SonnetApplication.fetchNovelDetails(
    key: NovelKey
): NovelDetails? {
    val load =
        loadState { gateway(key.source).use { it.novel(key.path) } }
    return (load as? LoadState.Ready)?.value?.details()
}

@Composable
internal fun WithShelf(
    stack: NavBackStack<NavKey>,
    content: @Composable (NovelShelf, ShelfCallbacks) -> Unit
) {
    val app = sonnetApp()
    val novels = app.novels
    val shelf by novels.shelf.collectAsStateWithLifecycle(null)
    var held by remember { mutableStateOf<NovelRecord?>(null) }
    val scope = rememberCoroutineScope()
    val callbacks = remember(stack) {
        ShelfCallbacks(
            onNovel = { stack.open(it) },
            onRead = { novel ->
                novel.place?.let {
                    stack.open(ReadPage(novel.page(), it))
                }
            },
            onHold = { held = it },
            onList = { stack.open(ShelfPage(it)) }
        )
    }
    content(shelf ?: return, callbacks)
    held?.let { novel ->
        RecordSheet(novel, { held = null }) { change ->
            val _ = scope.launch {
                novels.editAloud(novel, app.notices, change)
            }
        }
    }
}
