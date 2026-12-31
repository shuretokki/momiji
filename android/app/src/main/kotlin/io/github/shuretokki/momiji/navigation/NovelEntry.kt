package io.github.shuretokki.momiji.navigation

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
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.library.editAloud
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.library.record
import io.github.shuretokki.momiji.novel.NovelActions
import io.github.shuretokki.momiji.novel.NovelCallbacks
import io.github.shuretokki.momiji.novel.NovelScreen
import io.github.shuretokki.momiji.novel.NovelState
import io.github.shuretokki.momiji.novel.NovelViewModel
import io.github.shuretokki.momiji.novel.QuickLookSheet
import io.github.shuretokki.momiji.novel.novelViewModel
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.routes.SourcePage
import io.github.shuretokki.momiji.runtime.MomijiApplication
import kotlinx.coroutines.launch

/**
 * Register full novel pages that mark chapter lists as seen on visits.
 *
 * @param stack Back stack for leaving this novel or opening its links.
 * @param appearance Display preferences for expanded covers.
 */
internal fun EntryProviderScope<NavKey>.novelEntry(
    stack: NavBackStack<NavKey>,
    appearance: State<Appearance>
) = entry<NovelPage>(
    metadata = { mapOf(ROUTE_KEY to it) }
) { route ->
    WithNovel(route) { state, actions ->
        NoteVisit(state)
        NovelScreen(
            state.copy(coverQuality = appearance.value.coverQuality),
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
 * @param onHide Hide action for Home, or null to omit that option.
 * @param content Page that receives a function to show a novel.
 */
@Composable
internal fun WithQuickLook(
    stack: NavBackStack<NavKey>,
    onHide: ((NovelPage) -> Unit)? = null,
    content: @Composable (peek: (NovelPage) -> Unit) -> Unit
) {
    var shown by remember { mutableStateOf<NovelPage?>(null) }
    content { shown = it }
    val route = shown ?: return
    val close = { shown = null }
    WithNovel(route) { state, actions ->
        val calls = novelCallbacks(stack, state, close)
        val hide = onHide?.let { { it(route) } }
        QuickLookSheet(state, actions, calls, hide) {
            stack.open(route)
        }
    }
}

/**
 * Load one novel and include its local shelf record if available.
 *
 * Wait for installed plugins before loading this novel.
 *
 * @param route Source and path of this novel, with its display data.
 * @param content Receives novel state, any shelf record, and actions.
 */
@Composable
private fun WithNovel(
    route: NovelPage,
    content: @Composable (NovelState, NovelActions) -> Unit
) {
    val plugins = installedPlugins() ?: return
    LoadedNovel(
        momijiApp(),
        route,
        plugins.find(route.source),
        content = content
    )
}

@Composable
private fun LoadedNovel(
    app: MomijiApplication,
    route: NovelPage,
    plugin: InstalledPlugin?,
    model: NovelViewModel =
        viewModel(key = "${route.source} ${route.path.text}") {
            novelViewModel(route, plugin, app.gateway(route.source))
        },
    content: @Composable (NovelState, NovelActions) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    val shelf by app.novels.shelf.collectAsStateWithLifecycle(null)
    val record = shelf?.find(NovelKey(route.source, route.path))
    WithSourceIcon(plugin) {
        val kind = shelf?.sourceKind(route.source) ?: state.sourceKind
        content(state.copy(record = record, sourceKind = kind), model)
    }
}

/**
 * Mark listed chapters as seen when a kept novel's full list loads.
 *
 * @param state Novel state with a source reply and shelf record.
 */
@Composable
private fun NoteVisit(state: NovelState) {
    val novels = momijiApp().novels
    val kept = state.record?.kept == true
    LaunchedEffect(state.route, state.novel, kept) {
        val novel = state.novel
        if (kept && novel != null) novels.look(state.seed(), novel)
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
    val app = momijiApp()
    val seed = state.seed()
    val page = seed.page()
    return NovelCallbacks(
        onBack = onBack,
        onRead = {
            val at = ReadingPlace(it.path, it.name, state.pageOf(it))
            stack.open(ReadPage(page, at))
        },
        onContinue = { stack.resumeReading(page, it) },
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
                        seenCount = count ?: it.seenCount,
                        saidKind = state.novel?.kind ?: it.saidKind
                    )
                }
            }
        }
    )
}
