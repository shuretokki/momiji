package io.github.shuretokki.sonnet

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.shuretokki.sonnet.design.DialogChoices
import io.github.shuretokki.sonnet.design.DialogText
import io.github.shuretokki.sonnet.design.SettingNote
import io.github.shuretokki.sonnet.design.SettingRow
import io.github.shuretokki.sonnet.design.SonnetDialog

/**
 * Offer to clear kept pictures and reading history.
 *
 * History asks first, because reading places cannot come back.
 */
@Composable
internal fun ClearSettings(
    picturesSize: String,
    callbacks: SettingsCallbacks
) {
    var asks by rememberSaveable { mutableStateOf(false) }
    SettingRow(
        stringResource(R.string.clear_pictures),
        Modifier.clickable(
            role = Role.Button,
            onClick = callbacks.onClearPictures
        ),
        R.drawable.ph_hard_drives
    ) { SettingNote(picturesSize) }
    SettingRow(
        stringResource(R.string.clear_history),
        Modifier.clickable(role = Role.Button) { asks = true },
        R.drawable.ph_clock_counter_clockwise
    )
    if (!asks) return
    SonnetDialog(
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
