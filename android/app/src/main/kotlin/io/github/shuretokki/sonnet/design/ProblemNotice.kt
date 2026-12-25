package io.github.shuretokki.sonnet.design

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.SandboxMissing
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceBroken

@Composable
fun ProblemNotice(
    error: PluginException,
    sourceName: String,
    onRetry: () -> Unit,
    onAnswer: (allowed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (title, note) = when (error) {
        is HostApprovalNeeded -> {
            HostApprovalDialog(sourceName, error, onAnswer)
            return
        }

        is SiteFailed -> R.string.site_error to R.string.site_note

        is ChallengeNeeded -> R.string.challenge to R.string.check_note

        is SourceBroken -> R.string.source_error to R.string.source_note

        is SandboxMissing -> R.string.sandbox to R.string.sandbox_note
    }
    EmptyNotice(
        R.drawable.ph_compass,
        stringResource(title),
        stringResource(note),
        modifier
    ) {
        Button(onRetry) { Text(stringResource(R.string.retry)) }
    }
}
