package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import io.github.shuretokki.sonnet.home.HiddenNovel
import io.github.shuretokki.sonnet.home.HomeCallbacks
import io.github.shuretokki.sonnet.home.HomeFeed
import io.github.shuretokki.sonnet.home.HomePageActions
import io.github.shuretokki.sonnet.home.HomeRefreshState
import io.github.shuretokki.sonnet.home.HomeRequests
import io.github.shuretokki.sonnet.home.HomeScreen
import io.github.shuretokki.sonnet.home.HomeState
import io.github.shuretokki.sonnet.home.HomeViewModel
import io.github.shuretokki.sonnet.home.Offers
import io.github.shuretokki.sonnet.home.homeCache
import io.github.shuretokki.sonnet.home.homeSources
import io.github.shuretokki.sonnet.home.setHiddenAloud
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
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.routes.page
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import io.github.shuretokki.sonnet.source.LoadState
import io.github.shuretokki.sonnet.source.firstStep
import io.github.shuretokki.sonnet.source.loadState
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Register Home, Library, and full lists with shared shelf actions.
 *
 * @param stack Back stack that receives novel and shelf links.
 * @param frame Live tab layout for Home and Library.
 * @param onBrowse Action for Browse from an empty Library.
 */
internal fun EntryProviderScope<NavKey>.shelfEntries(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>,
    onBrowse: () -> Unit
) {
    homeEntry(stack, frame)
    libraryEntries(stack, frame, onBrowse)
}

private fun EntryProviderScope<NavKey>.homeEntry(
    stack: NavBackStack<NavKey>,
    frame: State<TabFrame>
) {
    entry<Home>(metadata = { mapOf(ROUTE_KEY to it) }) {
        val app = sonnetApp()
        val plugins = installedPlugins() ?: return@entry
        val model = viewModel { homeModel(app) }
        val offers by model.offers.collectAsStateWithLifecycle()
        val refresh = homeVisit(model, stack.last() == Home)
        val scope = rememberCoroutineScope()
        var pickSourceName by remember { mutableStateOf<String?>(null) }
        WithShelf(stack) { shelf, callbacks ->
            val today = app.novels.today()
            val state = homeState(shelf, offers, plugins, today)
            val hide = pickSourceName?.let { name ->
                { p: NovelPage ->
                    val _ = scope.launch {
                        val key = NovelKey(p.source, p.path)
                        val now = System.currentTimeMillis()
                        val novel = HiddenNovel(key, p.name, name, now)
                        app.homeCache.setHiddenAloud(novel, app.notices)
                    }
                }
            }
            WithQuickLook(stack, hide) { peek ->
                val show: (NovelPage, Boolean) -> Unit = { p, pick ->
                    pickSourceName = if (pick) {
                        plugins.find(p.source)?.name ?: p.source.id
                    } else {
                        null
                    }
                    peek(p)
                }
                val calls = homeCallbacks(stack, model, callbacks, show)
                HomeScreen(state, calls, refresh, frame = frame.value)
            }
        }
    }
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
    checkNovels = { fail ->
        app.novels.check { key ->
            val novel = app.fetchNovelDetails(key)
            if (novel == null) fail(key)
            novel
        }
    },
    feed = HomeFeed(
        shelf = app.novels.shelf,
        store = app.homeCache,
        fetchGenres = { key ->
            app.gateway(key.source).use { it.novel(key.path) }
                .details().genres
        }
    )
)

private suspend fun SonnetApplication.fetchNovelDetails(
    key: NovelKey
): NovelDetails? {
    val load =
        loadState { gateway(key.source).use { it.novel(key.path) } }
    return (load as? LoadState.Ready)?.value?.details()
}

@Composable
private fun homeVisit(
    model: HomeViewModel,
    active: Boolean
): HomeRefreshState {
    if (!active) return HomeRefreshState.Idle
    DisposableEffect(model) {
        model.onOpen()
        onDispose { model.onClose() }
    }
    return model.refreshState.collectAsStateWithLifecycle().value
}

@Composable
private fun homeState(
    shelf: NovelShelf,
    offers: Offers,
    plugins: PluginStore,
    today: Long
): HomeState {
    val cache = offers.cache
    val picks = remember(offers.popular, shelf, today, cache) {
        suggest(offers.popular, shelf, today, cache)
    }
    return HomeState(
        shelf,
        picks,
        today,
        plugins.firstStep(),
        offers,
        pluginUpdates(plugins)
    )
}

/**
 * Look for installed plugins with newer versions in their lists.
 *
 * Request a refresh when this content enters composition or installed
 * plugins draw from a different set of lists.
 *
 * @param store Snapshot of installed plugins and their list addresses.
 * @return Plugins with updates, or an empty list until any are known.
 */
@Composable
private fun pluginUpdates(store: PluginStore): List<InstalledPlugin> {
    val news = sonnetApp().pluginUpdates
    LaunchedEffect(store.installed.map { it.listUrl }.toSet()) {
        news.refresh()
    }
    return news.updates.collectAsStateWithLifecycle(emptyList()).value
}

private fun homeCallbacks(
    stack: NavBackStack<NavKey>,
    model: HomeViewModel,
    callbacks: ShelfCallbacks,
    peek: (NovelPage, Boolean) -> Unit
) = HomeCallbacks(
    callbacks,
    onSource = { stack.open(it.page()) },
    onPeek = peek,
    requests = HomeRequests(model::refresh, model::retry),
    pages = HomePageActions(
        { stack.open(PluginsPage) },
        { stack.open(Settings) }
    )
)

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

/**
 * Give a page live shelf data and a sheet for record edits.
 *
 * Wait for a shelf snapshot before showing content.
 *
 * @param stack Back stack for novels, reading places, and shelf lists.
 * @param content Page that uses this shelf and its actions.
 */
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
