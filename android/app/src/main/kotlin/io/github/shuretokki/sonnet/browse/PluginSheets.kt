package io.github.shuretokki.sonnet.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.health.CheckControls
import io.github.shuretokki.sonnet.browse.health.LastCheck
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun PluginDetailsSheet(
    row: PluginRow,
    actions: PluginActions,
    close: () -> Unit
) {
    val p = row.plugin
    val c = SonnetTheme.colors
    val text = SonnetTheme.text
    var ask by remember { mutableStateOf(false) }
    PluginSheet(close) {
        Text(
            p.name,
            Modifier.semantics { heading() },
            c.text,
            style = text.heading
        )
        Text(
            stringResource(R.string.plugins_version, p.current.version),
            color = c.textSoft,
            style = text.note
        )
        Text(p.site, color = c.text, style = text.body)
        LastCheck(p.health)
        CheckControls(
            row.status,
            R.string.health_check,
            { actions.check(listOf(p)) },
            actions::cancelCheck
        )
        row.latest?.let { entry ->
            SheetAction(R.string.check_code) { actions.update(entry) }
        }
        if (p.previous != null) {
            SheetAction(R.string.previous_version) { actions.goBack(p) }
        }
        SheetAction(R.string.uninstall) { ask = true }
    }
    if (ask) {
        ConfirmUninstall(p.name, { ask = false }) {
            actions.uninstall(p)
            close()
        }
    }
}

@Composable
private fun ConfirmUninstall(
    name: String,
    dismiss: () -> Unit,
    confirm: () -> Unit
) = AlertDialog(
    onDismissRequest = dismiss,
    confirmButton = { SheetAction(R.string.uninstall, confirm) },
    dismissButton = { SheetAction(R.string.plugins_cancel, dismiss) },
    title = {
        Text(
            stringResource(R.string.plugins_confirm_uninstall, name),
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
    }
)

@Composable
internal fun PluginListsSheet(
    state: PluginsState,
    actions: PluginActions,
    close: () -> Unit
) {
    val field = rememberTextFieldState()
    val url = field.text.toString().trim()
    val idle = !state.status.busy
    val ready = url.isNotEmpty() && url !in state.lists && idle
    var sent by remember { mutableStateOf<String?>(null) }
    val add = {
        if (ready) {
            sent = url
            actions.addList(url)
        }
    }
    LaunchedEffect(state.lists, sent) {
        if (sent?.let(state.lists::contains) == true) close()
    }
    PluginSheet(close) {
        EntryField(
            field,
            stringResource(R.string.plugins_address),
            onDone = add
        )
        Text(
            stringResource(R.string.plugins_address_note),
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.note
        )
        Button(add, enabled = ready) {
            SheetButtonLabel(R.string.plugins_add)
        }
        StatusLine(state.status)
        for (saved in state.lists) {
            SavedListRow(saved, idle) { actions.removeList(saved) }
        }
    }
}

@Composable
private fun SavedListRow(
    url: String,
    enabled: Boolean,
    remove: () -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
        url,
        Modifier.weight(1f),
        SonnetTheme.colors.text,
        style = SonnetTheme.text.body
    )
    TextButton(remove, enabled = enabled) {
        SheetButtonLabel(R.string.remove)
    }
}

@Composable
internal fun StatusLine(status: PluginStatus) {
    if (status.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Text(
        status.notice?.let { stringResource(it.text) } ?: return,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.body
    )
}

@Composable
private fun SheetAction(@StringRes label: Int, onClick: () -> Unit) =
    TextButton(onClick) { SheetButtonLabel(label) }

@Composable
private fun SheetButtonLabel(@StringRes label: Int) = Text(
    stringResource(label),
    color = LocalContentColor.current,
    style = SonnetTheme.text.label
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PluginSheet(
    close: () -> Unit,
    content: @Composable () -> Unit
) = ModalBottomSheet(
    close,
    sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(Dimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) { content() }
}
