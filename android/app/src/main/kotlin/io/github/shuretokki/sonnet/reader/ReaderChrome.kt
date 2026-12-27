package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

internal data class ReaderChrome(
    val chapter: ReadyChapter?,
    val controlsVisible: Boolean,
    val hideSystemBars: Boolean,
    val comicHint: ComicHint,
    val toggleControls: () -> Unit
) {
    val isComic get() = chapter?.isComic == true
}

internal data class ComicHint(
    val visible: Boolean,
    val dismiss: () -> Unit
)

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
    val hide = !visible && (comic || settings.fullScreen)
    val hint = rememberComicHint(
        comic && !visible,
        settings.knowsControls
    ) {
        actions.edit { it.copy(knowsControls = true) }
    }
    return ReaderChrome(chapter, visible, hide, hint) {
        when {
            strip == null -> Unit
            comic -> comicControls = !comicControls
            else -> textControls = !textControls
        }
    }
}

@Composable
private fun rememberComicHint(
    eligible: Boolean,
    knowsControls: Boolean,
    onShown: () -> Unit
): ComicHint {
    var showing by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val markSeen by rememberUpdatedState(onShown)
    val visible = eligible && (showing ?: !knowsControls)
    LaunchedEffect(visible) {
        if (visible && showing == null) {
            showing = true
            markSeen()
        } else if (!visible && showing == true) {
            showing = false
        }
    }
    return ComicHint(visible) { showing = false }
}
