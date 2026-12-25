package io.github.shuretokki.sonnet

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.appearance.Mode
import io.github.shuretokki.sonnet.design.MainPage
import io.github.shuretokki.sonnet.design.SettingsGroup
import io.github.shuretokki.sonnet.design.SettingsRow

@Composable
fun SettingsScreen(
    mode: Mode,
    onAppearance: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) = MainPage(R.string.settings, modifier, bottomPadding) {
    SettingsGroup {
        SettingsRow(
            R.drawable.ph_paint_brush,
            stringResource(R.string.appearance),
            onAppearance,
            note = stringArrayResource(R.array.modes)[mode.ordinal]
        )
    }
}
