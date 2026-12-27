package io.github.shuretokki.sonnet.design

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
import io.github.shuretokki.sonnet.shared.Dimens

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
