package io.github.shuretokki.momiji.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show one choice in a row of pages or formats.
 *
 * @param label Visible name of this choice.
 * @param active Whether this choice is selected.
 * @param onClick Action that selects this choice.
 * @param modifier Layout for this chip.
 * @param shape Outline for this chip.
 */
@Composable
internal fun PageChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MomijiTheme.shapes.small
) {
    val c = MomijiTheme.colors
    Box(
        modifier.widthIn(min = RowSize.touch).semantics {
            selected = active
        }
            .pressArea(
                shape,
                PaddingValues(vertical = RowSize.chipInset),
                onClick = onClick
            )
            .background(if (active) c.text else c.raised)
            .heightIn(min = RowSize.chip)
            .padding(horizontal = Dimens.spaceMd),
        Alignment.Center
    ) {
        Text(
            label,
            color = if (active) c.page else c.text,
            style = MomijiTheme.text.label
        )
    }
}
