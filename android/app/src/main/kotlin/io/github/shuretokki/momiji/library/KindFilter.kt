package io.github.shuretokki.momiji.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.PageChip
import io.github.shuretokki.momiji.design.focusRing
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Offer format choices that wrap when a page is narrow.
 *
 * @param choice Selected kind and action for choosing a different kind.
 * @param modifier Layout for this group.
 */
@Composable
internal fun KindFilter(
    choice: KindChoice,
    modifier: Modifier = Modifier
) = FlowRow(
    modifier.selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    val touch = LocalHapticFeedback.current
    for (kind in TitleKinds.choices) {
        val label = when (kind) {
            null -> R.string.kind_all
            TitleKind.Novel -> R.string.kind_novels
            TitleKind.Comic -> R.string.comics
        }
        PageChip(
            stringResource(label),
            choice.picked == kind,
            onClick = {
                if (choice.picked != kind) {
                    touch.performHapticFeedback(
                        HapticFeedbackType.SegmentTick
                    )
                    choice.onPick(kind)
                }
            },
            modifier = Modifier.focusRing(CircleShape),
            shape = CircleShape
        )
    }
}

/**
 * Offer Show all when a format filter has no matches.
 *
 * @param onShowAll Action that clears this filter.
 */
@Composable
internal fun EmptyKind(onShowAll: () -> Unit) = EmptyNotice(
    R.drawable.solar_notebook_bookmark,
    stringResource(R.string.kind_empty),
    stringResource(R.string.kind_empty_note)
) {
    MomijiButton(stringResource(R.string.kind_show_all), onShowAll)
}
