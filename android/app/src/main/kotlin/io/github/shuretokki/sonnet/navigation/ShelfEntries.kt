package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.FirstStep
import io.github.shuretokki.sonnet.HomeCallbacks
import io.github.shuretokki.sonnet.HomeScreen
import io.github.shuretokki.sonnet.HomeState
import io.github.shuretokki.sonnet.LibraryScreen
import io.github.shuretokki.sonnet.SonnetApplication
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.loadState
import io.github.shuretokki.sonnet.home.HomeViewModel
import io.github.shuretokki.sonnet.home.suggest
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.RecordSheet
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfListScreen
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.pluginStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal fun EntryProviderScope<NavKey>.shelfEntries(
    stack: NavBackStack<NavKey>,
    bottomPadding: State<Dp>,
    onBrowse: () -> Unit
) {
    entry<Home>(metadata = { mapOf(ROUTE_KEY to it) }) {
        val app = sonnetApp()
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel { homeModel(app) }
        val offers by model.offers.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { model.refresh() }
        WithShelf(stack) { shelf, callbacks ->
            val picks =
                remember(offers, shelf) { suggest(offers, shelf) }
            HomeScreen(
                HomeState(
                    shelf,
                    picks,
                    app.novels.today(),
                    plugins.firstStep()
                ),
                HomeCallbacks(
                    callbacks,
                    onSource = { stack.open(it.page()) },
                    onPlugins = { stack.open(PluginsPage) }
                ),
                bottomPadding = bottomPadding.value
            )
        }
    }
    libraryEntries(stack, bottomPadding, onBrowse)
}

private fun EntryProviderScope<NavKey>.libraryEntries(
    stack: NavBackStack<NavKey>,
    bottomPadding: State<Dp>,
    onBrowse: () -> Unit
) {
    entry<Library>(metadata = { mapOf(ROUTE_KEY to it) }) {
        val today = sonnetApp().novels.today()
        WithShelf(stack) { shelf, callbacks ->
            LibraryScreen(
                shelf,
                today,
                callbacks,
                onBrowse,
                bottomPadding.value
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

private fun PluginStore.firstStep() = when {
    installed.isNotEmpty() -> null
    lists.isEmpty() -> FirstStep.AddList
    else -> FirstStep.Install
}

private fun homeModel(app: SonnetApplication) = HomeViewModel(
    app.pluginStore.data.map { it.installed },
    popular = { p ->
        app.gateway(SourceKey(p.listUrl, p.id)).use {
            it.popular(1, latest = false)
        }
    },
    checkNovels = { app.novels.check(app::chapterCount) }
)

/** Count chapters, or return null for paged lists and failures. */
private suspend fun SonnetApplication.chapterCount(
    key: NovelKey
): Int? {
    val load =
        loadState { gateway(key.source).use { it.novel(key.path) } }
    val novel = (load as? LoadState.Ready)?.value ?: return null
    return novel.chapters.distinctBy { it.path }.size
        .takeIf { (novel.totalPages ?: 1) <= 1 }
}

@Composable
private fun WithShelf(
    stack: NavBackStack<NavKey>,
    content: @Composable (NovelShelf, ShelfCallbacks) -> Unit
) {
    val novels = sonnetApp().novels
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
            val _ = scope.launch { novels.edit(novel, change) }
        }
    }
}
