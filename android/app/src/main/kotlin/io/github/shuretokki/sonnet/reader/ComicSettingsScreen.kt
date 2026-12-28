package io.github.shuretokki.sonnet.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R

/**
 * Edit comic preferences over a scrollable picture preview.
 *
 * @param settings Comic and shared reader preferences.
 * @param onEdit Applies a change from a settings control.
 * @param onBack Leaves this settings screen.
 */
@Composable
internal fun ComicSettingsScreen(
    settings: ReaderSettings,
    onEdit: ReaderEdit,
    onBack: () -> Unit
) = ReaderSettingsFrame(
    title = stringResource(R.string.comics),
    tabs = arrayOf(
        stringResource(R.string.reading_page),
        stringResource(R.string.reading_screen)
    ),
    sample = { ComicSample(settings.comic, it, onBack) }
) { tab ->
    if (tab == 0) {
        ComicOptions(settings.comic, onEdit)
    } else {
        ScreenSettings(settings, onEdit)
        EndingSetting(settings, onEdit)
    }
}
