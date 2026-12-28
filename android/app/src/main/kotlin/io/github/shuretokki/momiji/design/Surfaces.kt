package io.github.shuretokki.momiji.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp

/**
 * Give an element a filled shape with this theme's edge.
 *
 * Cuts off content outside that shape.
 *
 * @param shape Outline to fill and clip to.
 * @param color Solid fill inside that outline.
 * @return Modifier for a card, menu or dialog.
 */
@Composable
@ReadOnlyComposable
internal fun Modifier.surface(shape: Shape, color: Color): Modifier =
    clip(shape).background(color).outlined(shape)

/**
 * Give an element a brushed fill with this theme's edge.
 *
 * Cuts off content outside that shape.
 *
 * @param shape Outline to fill and clip to.
 * @param color Brush for a gradient or other fill inside that outline.
 * @return Modifier for a card, menu or dialog.
 */
@Composable
@ReadOnlyComposable
internal fun Modifier.surface(shape: Shape, color: Brush): Modifier =
    clip(shape).background(color).outlined(shape)

/**
 * Draw a themed border and any shine defined by this palette.
 *
 * @param shape Outline to follow.
 * @return Modifier with a border and optional shine. Content can
 *     still extend outside this outline unless clipped separately.
 */
@Composable
@ReadOnlyComposable
fun Modifier.outlined(shape: Shape): Modifier {
    val c = MomijiTheme.colors
    val base = c.shine?.let { background(it, shape) } ?: this
    return base.border(
        width = LineSize.thin,
        brush = c.edge,
        shape = shape
    )
}

/**
 * Show one icon action on a shaped button with a themed background.
 *
 * @param icon Drawable resource for this button's icon.
 * @param label What a press does, for a screen reader.
 * @param onClick Action, or null to dim this button and ignore presses.
 * @param modifier Layout for this button.
 * @param mirrorInRtl Whether to flip this icon in right-to-left layout.
 */
@Composable
fun MomijiIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    mirrorInRtl: Boolean = false
) {
    val shape = MomijiTheme.shapes.small
    Box(
        modifier.size(RowSize.touch).dimUnless(onClick != null)
            .pressWhen(onClick != null).clip(shape).clickable(
                enabled = onClick != null,
                role = Role.Button,
                onClick = onClick ?: {}
            )
            .background(MomijiTheme.colors.card, shape).outlined(shape),
        contentAlignment = Alignment.Center
    ) {
        val mod = Modifier.size(IconSize.large)
        Icon(
            painterResource(icon),
            label,
            if (mirrorInRtl) mod.mirrorInRtl() else mod,
            tint = MomijiTheme.colors.text
        )
    }
}

/**
 * Fix a height for a shape that holds no text.
 *
 * @param height Preferred height in dp.
 * @return Modifier that sets this height within parent constraints.
 */
internal fun Modifier.shapeHeight(height: Dp) = height(height)
