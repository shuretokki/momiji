package io.github.shuretokki.sonnet.design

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

@Composable
@ReadOnlyComposable
internal fun Modifier.surface(shape: Shape, color: Color): Modifier =
    clip(shape).background(color).outlined(shape)

@Composable
@ReadOnlyComposable
internal fun Modifier.surface(shape: Shape, color: Brush): Modifier =
    clip(shape).background(color).outlined(shape)

@Composable
@ReadOnlyComposable
fun Modifier.outlined(shape: Shape): Modifier {
    val c = SonnetTheme.colors
    val base = c.shine?.let { background(it, shape) } ?: this
    return base.border(
        width = LineSize.thin,
        brush = c.edge,
        shape = shape
    )
}

@Composable
fun SonnetIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    mirrorInRtl: Boolean = false
) {
    val shape = SonnetTheme.shapes.small
    Box(
        modifier.size(RowSize.touch).dimUnless(onClick != null)
            .pressWhen(onClick != null).clip(shape).clickable(
                enabled = onClick != null,
                role = Role.Button,
                onClick = onClick ?: {}
            )
            .background(SonnetTheme.colors.card, shape).outlined(shape),
        contentAlignment = Alignment.Center
    ) {
        val mod = Modifier.size(IconSize.large)
        Icon(
            painterResource(icon),
            label,
            if (mirrorInRtl) mod.mirrorInRtl() else mod,
            tint = SonnetTheme.colors.text
        )
    }
}

/** Fix a height for a shape that holds no text. */
internal fun Modifier.shapeHeight(height: Dp) = height(height)
