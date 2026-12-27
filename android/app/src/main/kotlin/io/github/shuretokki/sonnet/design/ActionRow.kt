package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource

/**
 * Show one action of a sheet, with an icon before its name.
 *
 * @param icon Drawable resource for a decorative icon.
 * @param label Visible name of this action.
 * @param onClick Action, or null to dim this row and ignore presses.
 * @param modifier Layout for this row.
 * @param tint Color of both icon and label.
 */
@Composable
internal fun ActionRow(
    @DrawableRes icon: Int,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    tint: Color = SonnetTheme.colors.text
) = PressRow(
    onClick,
    modifier.heightIn(min = RowSize.plain).dimUnless(onClick != null),
    PressRowLayout.Spaced
) {
    Icon(
        painterResource(icon),
        null,
        Modifier.size(IconSize.large),
        tint
    )
    Text(label, color = tint, style = SonnetTheme.text.name)
}
