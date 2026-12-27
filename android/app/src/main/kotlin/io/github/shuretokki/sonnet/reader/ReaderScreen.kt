package io.github.shuretokki.sonnet.reader

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.PlainWeight
import io.github.shuretokki.sonnet.design.RecoloredTheme
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.Spinner
import io.github.shuretokki.sonnet.design.SpinnerSize
import io.github.shuretokki.sonnet.design.menuFadeSpring
import io.github.shuretokki.sonnet.design.pageFadeSpring
import io.github.shuretokki.sonnet.design.pageSlideSpring
import io.github.shuretokki.sonnet.design.pressPage
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.sourceui.LoadState
import io.github.shuretokki.sonnet.sourceui.ProblemNotice
import kotlinx.coroutines.delay

private const val SPINNER_DELAY_MS = 300L
private const val LOAD_AHEAD_SHARE = 0.8f

internal class ReaderLinks(
    val onBack: () -> Unit,
    val onSettings: () -> Unit,
    val onNovel: () -> Unit
)

@Composable
internal fun ReaderScreen(
    state: ReaderState,
    actions: ReaderActions,
    links: ReaderLinks,
    modifier: Modifier = Modifier
) {
    val settings = state.settings ?: return
    ChapterChangeFeedback(state.path)
    var controls by rememberSaveable { mutableStateOf(true) }
    val app = SonnetTheme.colors
    val colors = settings.colors(app)
    val place = rememberPlace(state)
    if (state.allowsChapterPrefetch) LoadAhead(state, place, actions)
    KeepPlace(state, place, actions)
    SystemBars(
        hidden = settings.fullScreen && !controls,
        dark = colors.dark,
        darkAfter = app.dark
    )
    RecoloredTheme(colors) {
        Box(
            modifier.fillMaxSize().background(colors.page)
                .awake(settings.keepScreenOn)
                .volumeKeys(settings.volumeKeys, place)
                .pressPage(
                    stringResource(R.string.toggle_controls)
                ) { controls = !controls },
            Alignment.Center
        ) {
            PlainWeight { Chapter(state, settings, place, actions) }
            Footer(!controls, state, settings, place, actions)
            Overlay(controls, Alignment.TopCenter) {
                ReaderTopBar(state.title, state.novelName, links)
            }
            Overlay(controls, Alignment.BottomCenter) {
                ReaderControls(state, app, place, actions, links)
            }
        }
    }
}

/** Show a hint once, then a footer, until an ending comes. */
@Composable
private fun BoxScope.Footer(
    visible: Boolean,
    state: ReaderState,
    settings: ReaderSettings,
    place: LazyListState,
    actions: ReaderActions
) {
    val atEnd by remember(place) { derivedStateOf(place::showsLast) }
    val free = visible && !atEnd
    val knows = settings.knowsControls
    Overlay(free && !knows, Alignment.BottomCenter) {
        ControlsHint { actions.edit { it.copy(knowsControls = true) } }
    }
    Overlay(free && knows && settings.footer, Alignment.BottomCenter) {
        ReaderFooter(state, settings.layout, place)
    }
}

private fun LazyListState.showsLast() = layoutInfo.run {
    visibleItemsInfo.lastOrNull()?.index == totalItemsCount - 1
}

@Composable
private fun ChapterChangeFeedback(path: ChapterPath) {
    val touch = LocalHapticFeedback.current
    var prior by remember { mutableStateOf(path) }
    LaunchedEffect(path) {
        if (path == prior) return@LaunchedEffect
        prior = path
        touch.performHapticFeedback(HapticFeedbackType.Confirm)
    }
}

@Composable
private fun BoxScope.Overlay(
    visible: Boolean,
    alignment: Alignment,
    content: @Composable () -> Unit
) = AnimatedVisibility(
    visible,
    Modifier.align(alignment),
    fadeIn(pageFadeSpring) + slideInVertically(pageSlideSpring) {
        if (alignment == Alignment.TopCenter) -it else it
    },
    fadeOut(pageFadeSpring) + slideOutVertically(pageSlideSpring) {
        if (alignment == Alignment.TopCenter) -it else it
    }
) { content() }

@Composable
private fun Chapter(
    state: ReaderState,
    settings: ReaderSettings,
    place: LazyListState,
    actions: ReaderActions
) {
    var list by rememberSaveable { mutableStateOf(false) }
    AnimatedContent(
        shownChapter(ChapterFrame(state, place)),
        Modifier.fillMaxSize(),
        transitionSpec = {
            fadeIn(menuFadeSpring) togetherWith fadeOut(menuFadeSpring)
        },
        contentAlignment = Alignment.Center,
        contentKey = { it?.key }
    ) { frame ->
        if (frame == null) return@AnimatedContent
        val shown = transition.targetState == EnterExitState.Visible
        val live = shown && state.blocks !is LoadState.Loading
        val mod = Modifier.semantics {
            if (!shown) hideFromAccessibility()
        }
        Box(mod, Alignment.Center) {
            ChapterBody(frame, settings, actions, live) {
                actions.showListPage(state.openPage.page)
                list = true
            }
        }
    }
    if (list) ChapterSheet(state, actions) { list = false }
}

private data class ChapterFrame(
    val state: ReaderState,
    val place: LazyListState
) {
    val key: Any get() = when (state.blocks) {
        LoadState.Loading -> LoadState.Loading
        is LoadState.Failed -> LoadState.Failed::class
        is LoadState.Ready -> state.opened.text
    }
}

@Composable
private fun shownChapter(frame: ChapterFrame): ChapterFrame? {
    var prior by remember { mutableStateOf<ChapterFrame?>(null) }
    val wait = frame.state.blocks is LoadState.Loading
    var late by remember(wait) { mutableStateOf(false) }
    LaunchedEffect(wait, frame.state.opened) {
        if (!wait || late) return@LaunchedEffect
        delay(SPINNER_DELAY_MS)
        late = true
        prior = null
    }
    if (!wait) SideEffect { prior = frame }
    return if (wait && !late) prior else frame
}

@Composable
private fun ChapterBody(
    frame: ChapterFrame,
    settings: ReaderSettings,
    actions: ReaderActions,
    active: Boolean,
    onList: () -> Unit
) {
    val state = frame.state
    val end = if (active) {
        EndCallbacks(actions::move, onList)
    } else {
        EndCallbacks({}, {})
    }
    when (val load = state.blocks) {
        LoadState.Loading -> Spinner(size = SpinnerSize.Page)

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            { if (active) actions.retry() },
            { if (active) actions.answerHosts(it) }
        )

        is LoadState.Ready -> state.strip?.let {
            ChapterView(
                ReadingText(it, state.ways, state.novelName),
                settings,
                frame.place,
                end
            )
        }
    }
}

@Composable
private fun LoadAhead(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions
) = LaunchedEffect(
    place,
    state.listLoad,
    state.strip,
    state.settings?.ending
) {
    if (state.blocks !is LoadState.Ready) return@LaunchedEffect
    snapshotFlow {
        val info = place.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
        last > info.totalItemsCount * LOAD_AHEAD_SHARE
    }.collect { near ->
        when {
            !near -> Unit

            state.settings?.ending == ChapterEnding.Scroll ->
                actions.extend()

            else -> actions.loadAhead()
        }
    }
}

@Composable
internal fun SystemBars(
    hidden: Boolean,
    dark: Boolean,
    darkAfter: Boolean
) {
    val win = LocalActivity.current?.window ?: return
    DisposableEffect(win, hidden, dark, darkAfter) {
        val bars = WindowCompat.getInsetsController(win, win.decorView)
        val all = WindowInsetsCompat.Type.systemBars()
        bars.isAppearanceLightStatusBars = !dark
        bars.isAppearanceLightNavigationBars = !dark
        if (hidden) bars.hide(all) else bars.show(all)
        onDispose {
            bars.isAppearanceLightStatusBars = !darkAfter
            bars.isAppearanceLightNavigationBars = !darkAfter
            bars.show(all)
        }
    }
}
