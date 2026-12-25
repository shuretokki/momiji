package io.github.shuretokki.sonnet.reader

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.chapters.ChapterSheet
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.PlainWeight
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.RecoloredTheme
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pageFadeSpring
import io.github.shuretokki.sonnet.design.pageSlideSpring
import io.github.shuretokki.sonnet.design.riseIn
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce

private const val SPINNER_DELAY_MS = 300L
private const val KEEP_DELAY_MS = 300L
private const val LOAD_AHEAD_SHARE = 0.8f

internal class ReaderLinks(
    val onBack: () -> Unit,
    val onSettings: () -> Unit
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
    val colors = settings.background.colors(app)
    val place = rememberPlace(state)
    LoadAhead(state, place, actions)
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
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(
                        R.string.toggle_controls
                    )
                ) { controls = !controls },
            Alignment.Center
        ) {
            PlainWeight { Chapter(state, settings, place, actions) }
            Footer(!controls, state, settings, place)
            Overlay(controls, Alignment.TopCenter) {
                ReaderTopBar(state.title, links.onBack)
            }
            Overlay(controls, Alignment.BottomCenter) {
                ReaderControls(state, app, place, actions, links)
            }
        }
    }
}

/** Show a footer until an ending takes its place. */
@Composable
private fun BoxScope.Footer(
    visible: Boolean,
    state: ReaderState,
    settings: ReaderSettings,
    place: LazyListState
) {
    val atEnd by remember(place) { derivedStateOf(place::showsLast) }
    val shown = settings.footer && visible && !atEnd
    Overlay(shown, Alignment.BottomCenter) {
        ReaderFooter(state, settings.layout, place)
    }
}

private fun LazyListState.showsLast() = layoutInfo.run {
    visibleItemsInfo.lastOrNull()?.index == totalItemsCount - 1
}

/** Start a chapter at its top, or where reading stopped. */
@Composable
private fun rememberPlace(state: ReaderState) =
    rememberSaveable(state.opened, saver = LazyListState.Saver) {
        val at = state.start?.takeIf { it.path == state.opened }
        LazyListState(at?.item ?: 0, at?.offsetPx ?: 0)
    }

@Composable
private fun ChapterChangeFeedback(path: String) {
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
) = when (val load = state.blocks) {
    LoadState.Loading -> LateSpinner()

    is LoadState.Failed -> ProblemNotice(
        load.error,
        state.sourceName,
        actions::retry,
        actions::answerHosts
    )

    is LoadState.Ready -> Box(Modifier.riseIn(state.opened)) {
        var list by rememberSaveable { mutableStateOf(false) }
        state.strip?.let {
            ChapterView(
                ReadingText(it, state.ways, state.novelName),
                settings,
                place,
                EndCallbacks(actions::move) {
                    actions.showListPage(state.openPage.page)
                    list = true
                }
            )
        }
        if (list) ChapterSheet(state, actions) { list = false }
    }
}

@Composable
private fun LateSpinner() {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SPINNER_DELAY_MS)
        late = true
    }
    if (late) CircularProgressIndicator()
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

@OptIn(FlowPreview::class)
@Composable
private fun KeepPlace(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions
) = LaunchedEffect(place, state.title, state.strip) {
    val strip = state.strip ?: return@LaunchedEffect
    if (state.title.isEmpty()) return@LaunchedEffect
    snapshotFlow {
        place.firstVisibleItemIndex to
            place.firstVisibleItemScrollOffset
    }.debounce(KEEP_DELAY_MS).collect { (item, offset) ->
        actions.keepPlace(strip.spot(item), offset)
    }
}

@Composable
private fun SystemBars(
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
