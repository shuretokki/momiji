package io.github.shuretokki.momiji.navigation

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SettingRow
import io.github.shuretokki.momiji.update.UpdateState

/** Check on foreground entry and ask before both download and install. */
@Composable
internal fun UpdatePrompt() {
    val updates = momijiApp().appUpdates ?: return
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        updates.check(manual = false)
    }
    val state by updates.state.collectAsStateWithLifecycle()
    val prompt = state
    val context = LocalContext.current
    val version: String
    val note: String
    val action: Int
    when (prompt) {
        is UpdateState.Offer -> {
            version = prompt.update.version
            val size =
                Formatter.formatFileSize(context, prompt.update.size)
            note = stringResource(R.string.update_offer, size)
            action = R.string.update_download
        }

        is UpdateState.Ready -> {
            version = prompt.version
            note = stringResource(R.string.update_ready)
            action = R.string.install
        }

        UpdateState.Idle,
        UpdateState.Checking,
        is UpdateState.Downloading -> return
    }
    MomijiDialog(
        DialogChoices(R.string.plugins_cancel, action),
        onAnswer = { updates.answer(prompt, it, context) },
        onDismiss = { updates.answer(prompt, false, context) }
    ) {
        DialogText(
            stringResource(R.string.update_to_version, version),
            note
        )
    }
}

/**
 * Show an installed version beside its manual check.
 *
 * @param version Version name from Android.
 */
@Composable
internal fun CheckForUpdates(version: String) {
    val updates = momijiApp().appUpdates
    if (updates == null) {
        SettingRow(stringResource(R.string.version)) {
            SettingNote(version)
        }
        return
    }
    val state by updates.state.collectAsStateWithLifecycle()
    when (val step = state) {
        UpdateState.Checking ->
            LinkSetting(
                stringResource(R.string.update_checking),
                null,
                R.drawable.solar_restart
            )

        is UpdateState.Downloading -> LinkSetting(
            stringResource(R.string.update_cancel),
            step.cancel,
            R.drawable.solar_close
        )

        UpdateState.Idle,
        is UpdateState.Ready,
        is UpdateState.Offer -> LinkSetting(
            stringResource(R.string.update_check),
            { updates.check(manual = true) },
            R.drawable.solar_restart,
            stringResource(R.string.about_version, version)
        )
    }
}
