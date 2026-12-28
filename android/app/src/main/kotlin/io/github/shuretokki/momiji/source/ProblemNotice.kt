package io.github.shuretokki.momiji.source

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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.plugin.ChallengeNeeded
import io.github.shuretokki.momiji.plugin.HostApprovalNeeded
import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.plugin.SandboxMissing
import io.github.shuretokki.momiji.plugin.SiteFailed
import io.github.shuretokki.momiji.plugin.SourceBroken
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show recovery actions for a source failure or ask for host access.
 *
 * Leaving or completing a browser check retries this request, even
 * when a site shows no question.
 *
 * @param error Source failure that determines which actions appear.
 * @param sourceName Plugin name for a host access prompt.
 * @param onRetry Action to run this source request again.
 * @param onAnswer Action for a decision about requested hosts.
 * @param modifier Layout for an inline notice.
 */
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
    EmptyNotice(
        R.drawable.solar_compass,
        title,
        note,
        modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        val check = { open = true }
        NextSteps(onRetry, check.takeIf { error is ChallengeNeeded })
    }
    if (open && error is ChallengeNeeded) {
        // a check can pass without a visible question. leaving counts.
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
        MomijiButton(
            stringResource(R.string.retry),
            onRetry,
            look = if (onCheck == null) {
                ButtonLook.Accent
            } else {
                ButtonLook.Quiet
            }
        )
        if (onCheck != null) {
            MomijiButton(stringResource(R.string.verify_open), onCheck)
        }
    }
