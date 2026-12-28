package io.github.shuretokki.momiji.library

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shuretokki.momiji.design.Hold
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.titleLabels

/**
 * Show a novel by its name, for sources without covers.
 *
 * @param name Novel name.
 * @param kind Format of this title.
 * @param onClick This action runs when a person presses this row.
 * @param modifier Place in a card, from [cardRow].
 * @param hold Long-press action, or null to ignore a long press.
 */
@Composable
internal fun TitleRow(
    name: String,
    kind: TitleKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hold: Hold? = null
) = PressRow(
    onClick,
    modifier.heightIn(min = RowSize.plain),
    press = RowPress(hold = hold)
) {
    LabeledName(
        name,
        titleLabels(kind, TitleLabelPlace.TextRow),
        MomijiTheme.text.name,
        maxLines = 2,
        modifier = Modifier.padding(vertical = Dimens.spaceXs)
    )
}
