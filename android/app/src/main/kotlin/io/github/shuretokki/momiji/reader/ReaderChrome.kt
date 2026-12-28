package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlinx.coroutines.launch

private const val SCREEN_SHARE = 0.85f

internal data class ReaderChrome(
    val chapter: ReadyChapter?,
    val controlsVisible: Boolean,
    val hideSystemBars: Boolean,
    val comicHint: ComicHint,
    val showControls: (Boolean) -> Unit
) {
    val isComic get() = chapter?.isComic == true
    val canZoom get() = chapter?.hasComicPictures == true

    /** Switch reader control visibility using this chapter's state. */
    fun toggleControls() = showControls(!controlsVisible)
}

internal data class ComicHint(
    val visible: Boolean,
    val dismiss: () -> Unit
)

/**
 * Track reader controls and system bars for visible chapter content.
 *
 * Keep separate visibility choices for text and comics. Record a
 * first hint when comic controls are hidden.
 *
 * @param state Loaded chapters and identity of an opened chapter.
 * @param place List state that identifies a first visible chapter.
 * @param settings Full-screen preference and saved hint status.
 * @param actions Saves whether a person saw this hint.
 * @return Visible chapter, control state, and actions to change it.
 */
@Composable
internal fun rememberReaderChrome(
    state: ReaderState,
    place: LazyListState,
    settings: ReaderSettings,
    actions: ReaderActions
): ReaderChrome {
    val strip = state.strip
    val chapter by remember(place, strip) {
        derivedStateOf {
            strip?.spot(place.firstVisibleItemIndex)?.chapter
        }
    }
    val comic = chapter?.isComic == true
    var textControls by rememberSaveable { mutableStateOf(true) }
    var comicControls by rememberSaveable(state.opened.text) {
        mutableStateOf(false)
    }
    val controls = if (comic) comicControls else textControls
    val visible = strip == null || controls
    val hide = !visible && settings.fullScreen
    val hint = rememberComicHint(
        comic && !visible,
        settings.knowsControls
    ) {
        actions.edit { it.copy(knowsControls = true) }
    }
    return ReaderChrome(chapter, visible, hide, hint) { show ->
        when {
            strip == null -> Unit
            comic -> comicControls = show
            else -> textControls = show
        }
    }
}

@Composable
private fun rememberComicHint(
    eligible: Boolean,
    knowsControls: Boolean,
    onShow: () -> Unit
): ComicHint {
    var showing by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val markSeen by rememberUpdatedState(onShow)
    val visible = eligible && (showing ?: !knowsControls)
    SideEffect(visible) {
        if (visible && showing == null) {
            showing = true
            markSeen()
        } else if (!visible && showing == true) {
            showing = false
        }
    }
    return ComicHint(visible) { showing = false }
}

/**
 * Match system bars to a reading page or its visible controls.
 *
 * @param chrome Tracks control and system bar visibility.
 * @param dark Whether control colors use a dark theme.
 * @param comicShade Selected comic background, or null for app color.
 * @param darkAfter Whether a restored surface needs light icons.
 */
@Composable
internal fun ReaderBars(
    chrome: ReaderChrome,
    dark: Boolean,
    comicShade: Color?,
    darkAfter: Boolean
) {
    val shade = comicShade.takeUnless { chrome.controlsVisible }
    SystemBars(
        chrome.hideSystemBars,
        shade?.let { it == Color.Black } ?: dark,
        darkAfter,
        chrome.isComic
    )
}

/**
 * Hide controls during downward input and apply volume key scrolling.
 *
 * @param settings Enables volume key scrolling for this reader.
 * @param place List to scroll almost one viewport per volume step.
 * @param chrome Controls to hide when a finger or key moves down.
 * @return Modifier that observes scrolling and handles enabled keys.
 */
@Composable
internal fun Modifier.readingInput(
    settings: ReaderSettings,
    place: LazyListState,
    chrome: ReaderChrome
): Modifier {
    val scope = rememberCoroutineScope()
    val hide = { chrome.showControls(false) }
    return volumeKeys(settings.volumeKeys) { sign ->
        if (sign > 0) hide()
        val page = place.layoutInfo.viewportSize.height
        val _ = scope.launch {
            val _ = place.animateScrollBy(sign * page * SCREEN_SHARE)
        }
    }.onScrollDown(hide)
}

/**
 * Tell when a finger scrolls down, even once a page is at its end.
 *
 * @param action Step to take on each such movement.
 * @return Modifier that leaves scrolling itself unchanged.
 */
@Composable
private fun Modifier.onScrollDown(action: () -> Unit): Modifier {
    val act by rememberUpdatedState(action)
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val byHand = source == NestedScrollSource.UserInput
                if (byHand && available.y < 0) act()
                return Offset.Zero
            }
        }
    }
    return nestedScroll(connection)
}
