package io.github.shuretokki.momiji.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import io.github.shuretokki.momiji.R

private const val EXPANDED_CARET_DEG = 180f

/**
 * Turn a decorative caret up for an open row and down for a closed row.
 *
 * @param open Whether this row is expanded.
 * @param modifier Layout for this caret.
 * @param tint Color of this caret.
 */
@Composable
internal fun TurnCaret(
    open: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = MomijiTheme.colors.textSoft
) {
    val turn by animateFloatAsState(
        if (open) EXPANDED_CARET_DEG else 0f,
        menuSpring,
        label = "caret"
    )
    Icon(
        painterResource(R.drawable.solar_alt_arrow_down),
        null,
        modifier.rotate(turn),
        tint
    )
}
