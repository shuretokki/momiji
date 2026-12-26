package io.github.shuretokki.sonnet.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PLAIN_MS = 3_000L
private const val ACTION_MS = 5_000L
private const val SMALL_SCALE = 0.9f
private const val TINT_ALPHA = 0.16f
private const val PLAIN_ALPHA = 0.08f
private val SWIPE_AWAY = 40.dp

/**
 * One capsule on screen. Its last message stays while it leaves.
 *
 * @property scope Runs actions, even after a page or sheet closed.
 * @property open Opens a page from a message.
 */
internal class NoticeBar(
    val scope: CoroutineScope,
    val open: (NavKey) -> Unit
) {
    /** Sheets above a page, each in a window of its own. */
    val sheets = mutableStateListOf<Any>()
    var notice by mutableStateOf<Notice?>(null)
        private set
    var shown by mutableStateOf(false)
        private set
    var held by mutableStateOf(false)
    val drag = Animatable(Offset.Zero, Offset.VectorConverter)

    suspend fun show(next: Notice) {
        notice = next
        shown = true
        if (!held) drag.snapTo(Offset.Zero)
    }

    fun close() {
        shown = false
    }
}

internal val LocalNoticeBar =
    staticCompositionLocalOf<NoticeBar?> { null }

/**
 * Show messages in one capsule, which changes in place for a new one.
 *
 * @param notices Messages to show.
 */
@Composable
internal fun NoticeHost(notices: Notices) {
    val bar = LocalNoticeBar.current ?: return
    LaunchedEffect(notices, bar) { notices.all.collect(bar::show) }
    CloseLater(bar)
    val seen = remember { MutableTransitionState(false) }
    seen.targetState = bar.shown && bar.sheets.isEmpty()
    MovingCapsule(bar, seen) {}
}

/**
 * Show messages above an open sheet, whose window hides those below.
 *
 * @param onLeave Action that closes this sheet before a page opens.
 */
@Composable
internal fun NoticeAboveSheet(onLeave: () -> Unit) {
    val bar = LocalNoticeBar.current ?: return
    val sheet = remember { Any() }
    DisposableEffect(bar, sheet) {
        val _ = bar.sheets.add(sheet)
        onDispose { val _ = bar.sheets.remove(sheet) }
    }
    val seen = remember { MutableTransitionState(false) }
    seen.targetState = bar.shown && bar.sheets.lastOrNull() == sheet
    if (seen.isIdle && !seen.currentState) return
    Popup(WindowBottom) { MovingCapsule(bar, seen, onLeave) }
}

private object WindowBottom : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ) = IntOffset(
        (windowSize.width - popupContentSize.width) / 2,
        windowSize.height - popupContentSize.height
    )
}

@Composable
private fun MovingCapsule(
    bar: NoticeBar,
    seen: MutableTransitionState<Boolean>,
    onLeave: () -> Unit
) = AnimatedVisibility(
    seen,
    // a fade cuts off what moves outside its own bounds
    Modifier.swipeAway(bar),
    enter = slideInVertically(pageSlideSpring) { it } +
        fadeIn(menuSpring) + scaleIn(dockSpring, SMALL_SCALE),
    exit = slideOutVertically(pageSlideSpring) { it } +
        fadeOut(menuSpring) + scaleOut(dockSpring, SMALL_SCALE)
) {
    Capsule(bar) { action ->
        bar.close()
        action.page?.let {
            onLeave()
            bar.open(it)
        }
        val _ = bar.scope.launch { action.run() }
    }
}

/** Close a message after a while, but never under a finger. */
@Composable
private fun CloseLater(bar: NoticeBar) {
    val access = LocalAccessibilityManager.current
    LaunchedEffect(bar.notice, bar.shown, bar.held) {
        if (!bar.shown || bar.held) return@LaunchedEffect
        val acts = bar.notice?.action != null
        val time = if (acts) ACTION_MS else PLAIN_MS
        delay(
            access?.calculateRecommendedTimeoutMillis(
                time,
                containsText = true,
                containsControls = acts
            ) ?: time
        )
        bar.close()
    }
}

/** Follow a finger down or sideways, and leave after a short way. */
private fun Modifier.swipeAway(bar: NoticeBar) = pointerInput(bar) {
    coroutineScope {
        val end: () -> Unit = {
            bar.held = false
            val far = bar.drag.value.getDistance()
            if (far > SWIPE_AWAY.toPx()) {
                bar.close()
            } else {
                val _ = launch {
                    val _ = bar.drag.animateTo(Offset.Zero)
                }
            }
        }
        detectDragGestures(
            onDragStart = { bar.held = true },
            onDragEnd = end,
            onDragCancel = end
        ) { change, by ->
            change.consume()
            val to = bar.drag.value + by
            val down = to.copy(y = to.y.coerceAtLeast(0f))
            val _ = launch { bar.drag.snapTo(down) }
        }
    }
}.graphicsLayer {
    translationX = bar.drag.value.x
    translationY = bar.drag.value.y
}

@Composable
private fun Capsule(bar: NoticeBar, onAct: (NoticeAction) -> Unit) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    val close = stringResource(R.string.close_message)
    Box(
        Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)
            .shadow(12.dp, shape)
            .background(c.page, shape).background(c.raised, shape)
            .outlined(shape).pressPage(close, bar::close)
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        AnimatedContent(
            bar.notice,
            transitionSpec = {
                val swap = fadeIn(dockSpring) togetherWith
                    fadeOut(menuSpring)
                swap using SizeTransform(clip = false) { _, _ ->
                    spring(
                        Spring.DampingRatioNoBouncy,
                        dockSpring.stiffness
                    )
                }
            },
            contentAlignment = Alignment.CenterStart
        ) { notice -> if (notice != null) Message(notice, onAct) }
    }
}

@Composable
private fun Message(notice: Notice, onAct: (NoticeAction) -> Unit) =
    Row(
        Modifier.heightIn(min = 48.dp).height(IntrinsicSize.Min)
            .padding(start = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Bubble(notice)
        Text(
            stringResource(notice.text, notice.name.orEmpty()),
            Modifier.weight(1f, fill = false)
                .padding(10.dp, Dimens.spaceXs)
                .padding(end = Dimens.spaceXs),
            color = SonnetTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.setting
        )
        notice.action?.let {
            Action(stringResource(it.label)) { onAct(it) }
        }
    }

@Composable
private fun RowScope.Action(label: String, onClick: () -> Unit) {
    val c = SonnetTheme.colors
    Box(
        Modifier.width(1.dp).shapeHeight(20.dp)
            .background(c.text.copy(alpha = TINT_ALPHA))
    )
    Box(
        Modifier.align(Alignment.CenterVertically).fillMaxHeight()
            .pressRow(onClick = onClick)
            .padding(start = 14.dp, end = 20.dp),
        Alignment.Center
    ) {
        Text(
            label,
            color = c.action,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = SonnetTheme.text.note
        )
    }
}

@Composable
private fun Bubble(notice: Notice) {
    val c = SonnetTheme.colors
    val bad = MaterialTheme.colorScheme.error
    val (tint, fill) = when (notice.tone) {
        News.Done -> c.action to c.action.copy(alpha = TINT_ALPHA)
        News.Removed -> c.text to c.text.copy(alpha = PLAIN_ALPHA)
        News.Failed -> bad to bad.copy(alpha = TINT_ALPHA)
    }
    Box(
        Modifier.size(34.dp)
            .background(fill, SonnetTheme.shapes.small),
        Alignment.Center
    ) {
        Icon(
            painterResource(notice.icon),
            null,
            Modifier.size(18.dp),
            tint
        )
    }
}
