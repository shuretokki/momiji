package io.github.shuretokki.momiji.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.shuretokki.momiji.shared.Dimens

private val MENU_WIDTH = 248.dp
private val MENU_MAX_HEIGHT = 360.dp
private const val CLOSED_SCALE = 0.92f

/**
 * Show a menu above or below its button.
 *
 * If there is more room above, this menu opens above. Otherwise, this
 * menu opens below. A long menu scrolls within its available height.
 *
 * @param anchor Button content that receives a function to open a menu.
 * @param width Preferred width in dp, limited by window width.
 * @param title If present, show this setting name above menu rows.
 * @param content Menu rows that receive a function to close a menu.
 */
@Composable
internal fun AnchoredMenu(
    anchor: @Composable (open: () -> Unit) -> Unit,
    width: Dp = MENU_WIDTH,
    title: String? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val shown = remember { MutableTransitionState(false) }
    var room by remember { mutableStateOf(Room(0, 0, true)) }
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val menuPx = with(density) { width.toPx() }
    Box(
        Modifier.onGloballyPositioned {
            val box = it.boundsInWindow()
            room = Room(
                box.top.toInt() - insets.getTop(density),
                window.height - box.bottom.toInt() -
                    insets.getBottom(density),
                box.alignsRight(ltr, menuPx, window.width)
            )
        }
    ) {
        anchor { shown.targetState = true }
        if (shown.currentState || shown.targetState) {
            val close = { shown.targetState = false }
            Popup(
                remember(room) { BesideAnchor(room) },
                close,
                PopupProperties(focusable = true)
            ) { MenuCard(shown, room, width, title) { content(close) } }
        }
    }
}

/**
 * Record space inside safe window insets for placing a menu.
 *
 * @property abovePx Room above an anchor in pixels.
 * @property belowPx Room below an anchor in pixels.
 * @property alignsRight Whether to align an anchor's and menu's
 *     right edges before fitting a menu to window bounds.
 */
private data class Room(
    val abovePx: Int,
    val belowPx: Int,
    val alignsRight: Boolean
) {
    val opensDown get() = belowPx >= abovePx
    val largestPx get() = maxOf(abovePx, belowPx)
}

/**
 * Prefer a button's end edge when a menu fits within that window.
 *
 * @param ltr Whether layout runs left to right.
 * @param menu Preferred menu width in pixels.
 * @param window Window width in pixels.
 * @return True to align right edges, or false to align left edges.
 */
private fun Rect.alignsRight(ltr: Boolean, menu: Float, window: Int) =
    if (ltr) right >= menu else left + menu > window

private class BesideAnchor(private val room: Room) :
    PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = if (room.alignsRight) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val y = if (room.opensDown) {
            anchorBounds.bottom
        } else {
            anchorBounds.top - popupContentSize.height
        }
        val last = windowSize.width - popupContentSize.width
        return IntOffset(x.coerceIn(0, maxOf(0, last)), y)
    }
}

@Composable
private fun MenuCard(
    shown: MutableTransitionState<Boolean>,
    room: Room,
    width: Dp,
    title: String?,
    content: @Composable ColumnScope.() -> Unit
) {
    val origin = TransformOrigin(
        if (room.alignsRight) 1f else 0f,
        if (room.opensDown) 0f else 1f
    )
    val space = with(LocalDensity.current) { room.largestPx.toDp() }
    AnimatedVisibility(
        shown,
        enter = fadeIn(menuFadeSpring) +
            scaleIn(menuSpring, CLOSED_SCALE, origin),
        exit = fadeOut(menuFadeSpring) +
            scaleOut(menuSpring, CLOSED_SCALE, origin)
    ) {
        Column(
            Modifier.padding(vertical = Dimens.spaceXs)
                .width(width)
                .heightIn(max = minOf(MENU_MAX_HEIGHT, space))
                .surface(
                    MomijiTheme.shapes.large,
                    MomijiTheme.colors.raised
                )
                .verticalScroll(rememberScrollState())
                .padding(vertical = Dimens.spaceSm)
        ) {
            if (title != null) {
                Text(
                    title,
                    Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)
                        .semantics { heading() },
                    color = MomijiTheme.colors.textSoft,
                    style = MomijiTheme.text.label
                )
            }
            content()
        }
    }
}
