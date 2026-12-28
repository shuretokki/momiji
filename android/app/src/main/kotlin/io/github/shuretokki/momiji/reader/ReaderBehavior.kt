package io.github.shuretokki.momiji.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ChoiceSetting
import io.github.shuretokki.momiji.design.SwitchSetting

/**
 * Choose how to open a next chapter for comics and novels.
 *
 * @param settings Current reading preferences.
 * @param onEdit Applies a change to these preferences.
 */
@Composable
internal fun EndingSetting(
    settings: ReaderSettings,
    onEdit: ReaderEdit
) {
    ChoiceSetting(
        R.string.next_chapter,
        R.array.chapter_endings,
        settings.ending
    ) { picked -> onEdit { it.copy(ending = picked) } }
}

/**
 * Show controls for shared display and volume key behavior.
 *
 * @param settings Current reading preferences.
 * @param onEdit Applies a change to these preferences.
 */
@Composable
internal fun ScreenSettings(
    settings: ReaderSettings,
    onEdit: ReaderEdit
) {
    SwitchSetting(
        stringResource(R.string.full_screen),
        settings.fullScreen,
        onChange = { on -> onEdit { it.copy(fullScreen = on) } }
    )
    SwitchSetting(
        stringResource(R.string.keep_screen_on),
        settings.keepScreenOn,
        onChange = { on -> onEdit { it.copy(keepScreenOn = on) } }
    )
    SwitchSetting(
        stringResource(R.string.volume_keys),
        settings.volumeKeys,
        onChange = { on -> onEdit { it.copy(volumeKeys = on) } }
    )
}
