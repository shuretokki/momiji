package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.Fade
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.pressArea
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show an option with a distinct cue for each selection state.
 *
 * @param label Name shown on this chip.
 * @param pick Whether this option is neutral, wanted or avoided.
 * @param onClick Action that changes this option's selection.
 * @param modifier Layout for this chip.
 */
@Composable
internal fun FilterChip(
    label: String,
    pick: Pick,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MomijiTheme.colors
    val tone = when (pick) {
        Pick.None -> c.text
        Pick.Wanted -> c.action
        Pick.Avoided -> c.error
    }
    val state = pick.description(label)
    val fill = if (pick == Pick.None) {
        c.raised
    } else {
        tone.copy(alpha = Fade.TINT)
    }
    Row(
        modifier.widthIn(min = RowSize.touch)
            .semantics { stateDescription = state }
            .pressArea(
                MomijiTheme.shapes.small,
                PaddingValues(vertical = RowSize.chipInset),
                onClick = onClick
            )
            .background(fill)
            .heightIn(min = RowSize.chip)
            .padding(horizontal = Dimens.spaceSm),
        Arrangement.spacedBy(
            Dimens.spaceXs,
            Alignment.CenterHorizontally
        ),
        Alignment.CenterVertically
    ) {
        PickIcon(pick, tone)
        Text(label, color = tone, style = MomijiTheme.text.label)
    }
}

@Composable
@ReadOnlyComposable
private fun Pick.description(label: String) = when (this) {
    Pick.None -> stringResource(R.string.filter_any)
    Pick.Wanted -> stringResource(R.string.filter_wanted)
    Pick.Avoided -> stringResource(R.string.without, label)
}

@Composable
private fun PickIcon(pick: Pick, tone: Color) {
    val icon = when (pick) {
        Pick.None -> return
        Pick.Wanted -> R.drawable.solar_check
        Pick.Avoided -> R.drawable.solar_minus
    }
    Icon(
        painterResource(icon),
        null,
        Modifier.size(IconSize.small),
        tone
    )
}
