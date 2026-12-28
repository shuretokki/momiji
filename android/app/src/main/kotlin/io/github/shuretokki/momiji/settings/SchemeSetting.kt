package io.github.shuretokki.momiji.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Scheme
import io.github.shuretokki.momiji.design.LineSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.SettingRow
import io.github.shuretokki.momiji.design.momijiColors
import io.github.shuretokki.momiji.design.pickQuiet
import io.github.shuretokki.momiji.design.wallpaperAccent
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Preview color schemes as selectable swatches for this theme.
 *
 * Omit a wallpaper scheme when a wallpaper accent is unavailable.
 *
 * @param appearance Style used for previews and scheme to mark active.
 * @param onSelect Action that receives a selected scheme.
 */
@Composable
internal fun SchemeSetting(
    appearance: Appearance,
    onSelect: (Scheme) -> Unit
) = Column {
    SettingRow(stringResource(R.string.colour))
    val accent = wallpaperAccent()
    val names = stringArrayResource(R.array.appearance_schemes)
    val dark = MomijiTheme.colors.dark
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = Dimens.spaceXs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        for (scheme in Scheme.entries) {
            if (scheme == Scheme.Wallpaper && accent == null) continue
            val fill = momijiColors(
                appearance.copy(scheme = scheme),
                dark,
                accent
            ).heroStart
            Dot(
                fill,
                scheme == appearance.scheme,
                onClick = { onSelect(scheme) },
                modifier = Modifier.semantics {
                    contentDescription = names[scheme.ordinal]
                }
            )
        }
    }
}

private val DOT_SIZE = 28.dp

@Composable
private fun Dot(
    fill: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ring =
        if (selected) MomijiTheme.colors.text else Color.Transparent
    Box(
        modifier.size(RowSize.touch).pickQuiet(
            selected,
            Role.RadioButton,
            CircleShape,
            onClick
        ),
        Alignment.Center
    ) {
        Box(
            Modifier.size(DOT_SIZE).border(
                LineSize.thick,
                ring,
                CircleShape
            )
                .padding(Dimens.spaceXs).background(fill, CircleShape)
        )
    }
}
