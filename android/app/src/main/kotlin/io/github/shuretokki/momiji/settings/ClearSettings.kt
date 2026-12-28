package io.github.shuretokki.momiji.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SettingRow

/**
 * Offer to clear kept pictures and reading history.
 *
 * Ask for confirmation before clearing history. Clear pictures
 * without a confirmation dialog.
 *
 * @param picturesSize Formatted size of stored pictures for display.
 * @param callbacks Actions for clearing pictures and confirmed history.
 */
@Composable
internal fun ClearSettings(
    picturesSize: String,
    callbacks: SettingsCallbacks
) {
    var asks by rememberSaveable { mutableStateOf(false) }
    SettingRow(
        stringResource(R.string.clear_pictures),
        callbacks.onClearPictures,
        R.drawable.ph_hard_drives
    ) { SettingNote(picturesSize) }
    SettingRow(
        stringResource(R.string.clear_history),
        { asks = true },
        R.drawable.ph_clock_counter_clockwise
    )
    if (!asks) return
    MomijiDialog(
        DialogChoices(
            R.string.plugins_cancel,
            R.string.clear,
            destructive = true
        ),
        { accepted ->
            asks = false
            if (accepted) callbacks.onClearHistory()
        },
        onDismiss = { asks = false }
    ) {
        DialogText(
            stringResource(R.string.clear_history_question),
            stringResource(R.string.clear_history_note)
        )
    }
}
