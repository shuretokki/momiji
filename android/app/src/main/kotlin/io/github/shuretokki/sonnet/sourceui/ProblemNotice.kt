package io.github.shuretokki.sonnet.sourceui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.SandboxMissing
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceBroken
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
fun ProblemNotice(
    error: PluginException,
    sourceName: String,
    onRetry: () -> Unit,
    onAnswer: (allowed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (error is HostApprovalNeeded) {
        HostApprovalDialog(sourceName, error, onAnswer)
        return
    }
    val (title, note) = error.texts()
    var open by remember(error) { mutableStateOf(false) }
    val icon = R.drawable.ph_compass
    EmptyNotice(
        icon,
        title,
        note,
        modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        val check = { open = true }
        NextSteps(onRetry, check.takeIf { error is ChallengeNeeded })
    }
    if (open && error is ChallengeNeeded) {
        // a check can pass without a visible question, so leaving counts
        val leave = {
            open = false
            error.onVerified()
            onRetry()
        }
        VerificationSheet(error.url, error.profile, leave, leave)
    }
}

@Composable
@ReadOnlyComposable
private fun PluginException.texts(): Pair<String, String> {
    val (title, note) = when (this) {
        is SiteFailed, is HostApprovalNeeded ->
            R.string.site_error to R.string.site_note

        is ChallengeNeeded -> if (refused) {
            R.string.site_blocked to R.string.site_blocked_note
        } else {
            R.string.challenge to R.string.check_note
        }

        is SourceBroken -> R.string.source_error to R.string.source_note

        is SandboxMissing -> R.string.sandbox to R.string.sandbox_note
    }
    val own = (this as? SourceBroken)?.note
    return stringResource(title) to (own ?: stringResource(note))
}

@Composable
private fun NextSteps(onRetry: () -> Unit, onCheck: (() -> Unit)?) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        SonnetButton(
            stringResource(R.string.retry),
            onRetry,
            look = if (onCheck == null) {
                ButtonLook.Accent
            } else {
                ButtonLook.Quiet
            }
        )
        if (onCheck != null) {
            SonnetButton(stringResource(R.string.verify_open), onCheck)
        }
    }
