package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.library.editAloud
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.library.record
import io.github.shuretokki.sonnet.novel.NovelActions
import io.github.shuretokki.sonnet.novel.NovelCallbacks
import io.github.shuretokki.sonnet.novel.NovelScreen
import io.github.shuretokki.sonnet.novel.NovelState
import io.github.shuretokki.sonnet.novel.NovelViewModel
import io.github.shuretokki.sonnet.novel.QuickLookSheet
import io.github.shuretokki.sonnet.novel.novelViewModel
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.routes.SourcePage
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import kotlinx.coroutines.launch

internal fun EntryProviderScope<NavKey>.novelEntry(
    stack: NavBackStack<NavKey>
) = entry<NovelPage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    WithNovel(route) { state, actions ->
        NoteVisit(state)
        NovelScreen(
            state,
            actions,
            novelCallbacks(stack, state) {
                val _ = stack.remove(route)
            }
        )
    }
}

/**
 * Let a page show a novel in a sheet above itself.
 *
 * @param stack Pages that this sheet can open.
 * @param content Page that receives a function to show a novel.
 */
@Composable
internal fun WithQuickLook(
    stack: NavBackStack<NavKey>,
    content: @Composable (peek: (NovelPage) -> Unit) -> Unit
) {
    var shown by remember { mutableStateOf<NovelPage?>(null) }
    content { shown = it }
    val route = shown ?: return
    val close = { shown = null }
    WithNovel(route) { state, actions ->
        val calls = novelCallbacks(stack, state, close)
        QuickLookSheet(
            state,
            actions,
            NovelCallbacks(
                onBack = close,
                onRead = {
                    close()
                    calls.onRead(it)
                },
                onContinue = {
                    close()
                    calls.onContinue(it)
                },
                onSave = calls.onSave,
                onAuthor = {
                    close()
                    calls.onAuthor(it)
                }
            )
        ) {
            close()
            stack.open(route)
        }
    }
}

/** Load one novel, with what this phone keeps of it. */
@Composable
private fun WithNovel(
    route: NovelPage,
    content: @Composable (NovelState, NovelActions) -> Unit
) {
    val plugins = installedPlugins() ?: return
    LoadedNovel(sonnetApp(), route, plugins.find(route.source), content)
}

@Composable
private fun LoadedNovel(
    app: SonnetApplication,
    route: NovelPage,
    plugin: InstalledPlugin?,
    content: @Composable (NovelState, NovelActions) -> Unit,
    model: NovelViewModel =
        viewModel(key = "${route.source} ${route.path}") {
            novelViewModel(route, plugin, app.gateway(route.source))
        }
) {
    val state by model.state.collectAsStateWithLifecycle()
    val shelf by app.novels.shelf.collectAsStateWithLifecycle(null)
    val record = shelf?.find(NovelKey(route.source, route.path))
    WithSourceIcon(plugin) {
        content(state.copy(record = record), model)
    }
}

/** Mark listed chapters as seen once a person opens this novel. */
@Composable
private fun NoteVisit(state: NovelState) {
    val novels = sonnetApp().novels
    val listed = state.chapters.size.takeIf {
        state.novel != null && state.totalPages == 1
    }
    LaunchedEffect(state.route, listed) {
        if (listed != null) novels.look(state.seed(), state.chapters)
    }
}

private fun NovelState.seed() =
    route.copy(name = title, cover = cover).record(sourceName)

@Composable
private fun novelCallbacks(
    stack: NavBackStack<NavKey>,
    state: NovelState,
    onBack: () -> Unit
): NovelCallbacks {
    val scope = rememberCoroutineScope()
    val app = sonnetApp()
    val seed = state.seed()
    val read = { place: ReadingPlace ->
        stack.open(ReadPage(seed.page(), place))
    }
    return NovelCallbacks(
        onBack = onBack,
        onRead = {
            read(ReadingPlace(it.path, it.name, state.pageOf(it)))
        },
        onContinue = read,
        onAuthor = {
            stack.open(
                SourcePage(
                    state.route.source,
                    state.sourceName,
                    author = it
                )
            )
        },
        onSave = {
            val count = state.chapters.size
                .takeIf { state.totalPages == 1 && it > 0 }
            val _ = scope.launch {
                app.novels.editAloud(seed, app.notices) {
                    it.copy(
                        saved = !it.saved,
                        seenCount = count ?: it.seenCount
                    )
                }
            }
        }
    )
}
