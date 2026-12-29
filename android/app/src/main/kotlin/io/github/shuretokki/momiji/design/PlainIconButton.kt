package io.github.shuretokki.momiji.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

private val highlightInset = PaddingValues(4.dp)

/**
 * Show an icon button without a background, for rows and fields.
 *
 * @param icon Icon to draw.
 * @param label What a press does, for a screen reader.
 * @param onClick Action, or null to dim this button and ignore presses.
 * @param tint Color of its icon.
 * @param mirrorInRtl Whether to flip this icon in right-to-left layout.
 */
@Composable
internal fun PlainIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: (() -> Unit)?,
    tint: Color = MomijiTheme.colors.text,
    mirrorInRtl: Boolean = false
) = Box(
    Modifier.size(RowSize.touch).dimUnless(onClick != null)
        .pressWhen(onClick != null).pressArea(
            CircleShape,
            highlightInset,
            onClick != null,
            onClick ?: {}
        ),
    Alignment.Center
) {
    val mod = Modifier.size(IconSize.large)
    Icon(
        painterResource(icon),
        label,
        if (mirrorInRtl) mod.mirrorInRtl() else mod,
        tint
    )
}
