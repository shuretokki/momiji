package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Arrange custom row content in a full-width press target.
 *
 * @param onClick Action, or null to disable all presses on this row.
 * @param modifier Layout and decoration for this row.
 * @param layout Padding and spacing for row content.
 * @param press Screen reader action label and optional long press.
 * @param content Items arranged side by side in this row.
 */
@Composable
internal fun PressRow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    layout: PressRowLayout = PressRowLayout(),
    press: RowPress = RowPress(),
    content: @Composable RowScope.() -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = RowSize.touch)
        .pressRow(press.label, onClick != null, press.hold) {
            onClick?.invoke()
        }
        .padding(layout.padding),
    Arrangement.spacedBy(layout.gap),
    Alignment.CenterVertically,
    content
)

@Immutable
internal class RowPress(
    val label: String? = null,
    val hold: Hold? = null
)

@Immutable
internal class PressRowLayout(
    val padding: PaddingValues =
        PaddingValues(Dimens.spaceMd, Dimens.spaceSm),
    val gap: Dp = Dimens.spaceSm
) {
    companion object {
        val Bare = PressRowLayout(PaddingValues(0.dp), 0.dp)
        val Spaced = PressRowLayout(gap = Dimens.spaceMd)
    }
}
