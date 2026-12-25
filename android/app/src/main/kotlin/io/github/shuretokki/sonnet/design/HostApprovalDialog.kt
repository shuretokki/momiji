package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded

@Composable
fun HostApprovalDialog(
    sourceName: String,
    request: HostApprovalNeeded,
    onAnswer: (allowed: Boolean) -> Unit
) = AlertDialog(
    onDismissRequest = {},
    title = { Text(stringResource(R.string.approve, sourceName)) },
    text = {
        val text = request.hosts.sorted().joinToString("\n")
        Text(text, Modifier.verticalScroll(rememberScrollState()))
    },
    confirmButton = {
        TextButton({ onAnswer(true) }) {
            Text(stringResource(R.string.allow))
        }
    },
    dismissButton = {
        TextButton({ onAnswer(false) }) {
            Text(stringResource(R.string.deny))
        }
    }
)
