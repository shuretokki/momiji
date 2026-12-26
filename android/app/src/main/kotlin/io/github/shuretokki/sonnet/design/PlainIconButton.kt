package io.github.shuretokki.sonnet.design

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

private const val OFF_ALPHA = 0.35f
private val highlightInset = PaddingValues(4.dp)

/**
 * Show an icon button without a background, for rows and fields.
 *
 * @param label What a press does, for a screen reader.
 * @param enabled Whether a press does something.
 */
@Composable
internal fun PlainIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    tint: Color = SonnetTheme.colors.text,
    enabled: Boolean = true
) = Box(
    Modifier.size(48.dp).pressFeedback()
        .pressArea(CircleShape, highlightInset, enabled, onClick),
    Alignment.Center
) {
    Icon(
        painterResource(icon),
        label,
        Modifier.size(22.dp),
        if (enabled) tint else tint.copy(alpha = OFF_ALPHA)
    )
}
