package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R

@Composable
internal fun SettingsGear(
    onClick: () -> Unit,
    inCapsule: Boolean = false
) {
    val label = stringResource(R.string.settings)
    if (inCapsule) {
        PlainIconButton(R.drawable.ph_gear_six, label, onClick)
    } else {
        SonnetIconButton(R.drawable.ph_gear_six, label, onClick)
    }
}
