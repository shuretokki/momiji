package io.github.shuretokki.momiji.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R

/**
 * Show a gear with a localized label for opening settings.
 *
 * @param onClick Opens settings when pressed.
 * @param inCapsule Whether to omit an individual button background
 *     inside a shared capsule.
 */
@Composable
internal fun SettingsGear(
    onClick: () -> Unit,
    inCapsule: Boolean = false
) {
    val label = stringResource(R.string.settings)
    if (inCapsule) {
        PlainIconButton(R.drawable.solar_settings, label, onClick)
    } else {
        MomijiIconButton(R.drawable.solar_settings, label, onClick)
    }
}
