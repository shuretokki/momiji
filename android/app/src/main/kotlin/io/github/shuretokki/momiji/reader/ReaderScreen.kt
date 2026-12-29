package io.github.shuretokki.momiji.reader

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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PlainWeight
import io.github.shuretokki.momiji.design.RecoloredTheme
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.SpinnerSize
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.pageFadeSpring
import io.github.shuretokki.momiji.design.pageSlideSpring
import io.github.shuretokki.momiji.design.pressPage
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.reader.comic.ComicGestures
import io.github.shuretokki.momiji.reader.comic.rememberComicGestures
import io.github.shuretokki.momiji.reader.comic.rememberComicPages
import io.github.shuretokki.momiji.source.LoadState
import io.github.shuretokki.momiji.source.ProblemNotice
import kotlinx.coroutines.delay

private const val SPINNER_DELAY_MS = 300L
private const val LOAD_AHEAD_SHARE = 0.8f

/**
 * Show a chapter reader with navigation and controls over its content.
 *
 * Draw nothing until settings are available. Apply reader colors and
 * system bar visibility while this page is displayed.
 *
 * @param state Chapter content, loading status, and preferences.
 * @param actions Changes chapters, settings, and saved progress.
 * @param links Navigation out of this reader to other screens.
 * @param isTopEntry True when this reader is on top of its back stack.
 * @param modifier Layout for this reading surface.
 */
@Composable
internal fun ReaderScreen(
    state: ReaderState,
    actions: ReaderActions,
    links: ReaderLinks,
    isTopEntry: Boolean,
    modifier: Modifier = Modifier
) {
    val settings = state.settings ?: return
    ChapterChangeFeedback(state.path)
    val app = MomijiTheme.colors
    val place = rememberPlace(state)
    val chrome = rememberReaderChrome(state, place, settings, actions)
    val colors = if (chrome.isComic) app else settings.colors(app)
    val tint = settings.comic.color.shade
    val shade = tint.takeIf { chrome.isComic }
    val page = tint ?: app.page
    val frame = ChapterFrame(state, place, chrome.canZoom, page)
    val gestures = rememberComicGestures(
        state.opened,
        settings.comic.widthFraction,
        chrome::toggleControls
    )
    val label = stringResource(R.string.toggle_controls)
    if (state.allowsChapterPrefetch) LoadAhead(state, place, actions)
    ReaderBars(chrome, colors.dark, shade, app.dark)
    RecoloredTheme(colors) {
        Box(
            modifier.fillMaxSize().background(shade ?: colors.page)
                .awake(settings.keepScreenOn)
                .readingInput(settings, place, chrome)
                .pressPage(label, gestures.onTap),
            Alignment.Center
        ) {
            PlainWeight {
                Chapter(frame, settings, actions, gestures, isTopEntry)
            }
            Footer(chrome, state, settings, place, actions)
            Overlay(chrome.controlsVisible, Alignment.TopCenter) {
                ReaderTopBar(state, chrome.chapter, links)
            }
            Overlay(chrome.controlsVisible, Alignment.BottomCenter) {
                ReaderControls(state, app, place, actions, links)
            }
        }
    }
}

internal class ReaderLinks(
    val onBack: () -> Unit,
    val onSettings: (isComic: Boolean) -> Unit,
    val onNovel: () -> Unit
)

@Composable
private fun ChapterChangeFeedback(path: ChapterPath) {
    val touch = LocalHapticFeedback.current
    var prior by remember { mutableStateOf(path) }
    SideEffect(path) {
        if (path == prior) return@SideEffect
        prior = path
        touch.performHapticFeedback(HapticFeedbackType.Confirm)
    }
}

@Composable
private fun BoxScope.Footer(
    chrome: ReaderChrome,
    state: ReaderState,
    settings: ReaderSettings,
    place: LazyListState,
    actions: ReaderActions
) {
    val atEnd by remember(place) { derivedStateOf(place::showsLast) }
    val free = !chrome.controlsVisible && !atEnd
    val knows = settings.knowsControls
    val hint = if (chrome.isComic) {
        chrome.comicHint.visible
    } else {
        free && !knows
    }
    Overlay(hint, Alignment.BottomCenter) {
        ControlsHint {
            if (chrome.isComic) {
                chrome.comicHint.dismiss()
            } else {
                actions.edit { it.copy(knowsControls = true) }
            }
        }
    }
    val footer = free && knows && settings.footer && !chrome.isComic
    Overlay(footer, Alignment.BottomCenter) {
        ReaderFooter(state, settings.layout, place)
    }
}

private fun LazyListState.showsLast() = layoutInfo.run {
    visibleItemsInfo.lastOrNull()?.index == totalItemsCount - 1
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
    frame: ChapterFrame,
    settings: ReaderSettings,
    actions: ReaderActions,
    gestures: ComicGestures,
    isTopEntry: Boolean
) {
    val state = frame.state
    var list by rememberSaveable { mutableStateOf(false) }
    AnimatedContent(
        shownChapter(frame),
        Modifier.fillMaxSize(),
        transitionSpec = {
            fadeIn(menuFadeSpring) togetherWith fadeOut(menuFadeSpring)
        },
        contentAlignment = Alignment.Center,
        contentKey = { it?.key }
    ) { chapter ->
        if (chapter == null) return@AnimatedContent
        val shown = transition.targetState == EnterExitState.Visible
        val live = shown && state.blocks !is LoadState.Loading
        val mod = Modifier.semantics {
            if (!shown) hideFromAccessibility()
        }
        Box(mod, Alignment.Center) {
            val keep = live && isTopEntry
            val controls = ChapterControls(
                live,
                keep,
                keep && !list,
                gestures
            ) {
                actions.showListPage(state.openPage.page)
                list = true
            }
            ChapterBody(chapter, settings, actions, controls)
        }
    }
    if (list) ChapterSheet(state, actions) { list = false }
}

private data class ChapterFrame(
    val state: ReaderState,
    val place: LazyListState,
    val canZoomPictures: Boolean,
    val comicBackground: Color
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

private data class ChapterControls(
    val active: Boolean,
    val keepPlace: Boolean,
    val countTime: Boolean,
    val gestures: ComicGestures,
    val onList: () -> Unit
)

@Composable
private fun ChapterBody(
    frame: ChapterFrame,
    settings: ReaderSettings,
    actions: ReaderActions,
    controls: ChapterControls
) {
    val state = frame.state
    val active = controls.active
    when (val load = state.blocks) {
        LoadState.Loading -> Spinner(size = SpinnerSize.Page)

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            { if (active) actions.retry() },
            { if (active) actions.answerHosts(it) }
        )

        is LoadState.Ready -> {
            ReadyChapterView(frame, settings, actions, controls)
        }
    }
}

@Composable
private fun ReadyChapterView(
    frame: ChapterFrame,
    settings: ReaderSettings,
    actions: ReaderActions,
    controls: ChapterControls
) {
    val state = frame.state
    val strip = state.strip ?: return
    val place = frame.place
    val (active, _, _, gestures, onList) = controls
    val layout = remember(place) { { place.layoutInfo } }
    val pages = rememberComicPages(
        strip,
        active,
        layout,
        gestures
    ) ?: return
    val sizes = pages.readPictureSizes
    val width = settings.comic.widthFraction
    if (rememberComicRestoreReady(strip, place, sizes, width)) {
        val pics = remember(place) { mutableStateMapOf<Int, Unit>() }
        if (controls.countTime) {
            val time = actions.duration
            KeepDuration(strip, place, pics::containsKey, time)
        }
        val zoom = gestures.zoom
        if (controls.keepPlace) {
            KeepPlace(state, place, actions, zoom.pageScale, sizes)
        }
        val bg = frame.comicBackground
        val comic = ComicChapterLayout(pages, 0, zoom, bg, pics)
        val canZoom = frame.canZoomPictures
        val text = ReadingText(state, strip, active, canZoom, comic)
        val end = if (active) {
            EndCallbacks(actions::move, onList)
        } else {
            EndCallbacks({}, {})
        }
        ChapterView(text, settings, place, end, gestures)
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

/**
 * Set system bar visibility and contrast for a reading surface.
 *
 * Show bars again when this composition leaves. If no activity window
 * is available, skip this change.
 *
 * @param hidden Whether to hide status and navigation bars.
 * @param dark Whether this surface needs light system bar icons.
 * @param darkAfter Whether a restored surface needs light icons.
 * @param revealBarsOnSwipe Whether a swipe reveals hidden bars
 *     temporarily.
 */
@Composable
internal fun SystemBars(
    hidden: Boolean,
    dark: Boolean,
    darkAfter: Boolean,
    revealBarsOnSwipe: Boolean = false
) {
    val win = LocalActivity.current?.window ?: return
    DisposableEffect(win, hidden, dark, darkAfter, revealBarsOnSwipe) {
        val bars = WindowCompat.getInsetsController(win, win.decorView)
        val all = WindowInsetsCompat.Type.systemBars()
        val behavior = bars.systemBarsBehavior
        if (hidden && revealBarsOnSwipe) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat
                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        bars.isAppearanceLightStatusBars = !dark
        bars.isAppearanceLightNavigationBars = !dark
        if (hidden) bars.hide(all) else bars.show(all)
        onDispose {
            if (hidden && revealBarsOnSwipe) {
                bars.systemBarsBehavior = behavior
            }
            bars.isAppearanceLightStatusBars = !darkAfter
            bars.isAppearanceLightNavigationBars = !darkAfter
            bars.show(all)
        }
    }
}
