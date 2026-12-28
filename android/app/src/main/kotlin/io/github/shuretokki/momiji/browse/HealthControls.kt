package io.github.shuretokki.momiji.browse

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.plugin.HealthOutcome
import io.github.shuretokki.momiji.plugin.HealthState
import io.github.shuretokki.momiji.plugin.HealthStep
import io.github.shuretokki.momiji.plugin.PluginCheck
import java.text.DateFormat
import java.util.Date

/**
 * Pair check progress with a control to start or cancel checks.
 *
 * @param status Running check and any offline message.
 * @param startLabel String resource for starting a check.
 * @param onStart Action to run when no check is active.
 * @param onCancel Action to run when a check is active.
 */
@Composable
internal fun CheckControls(
    status: PluginStatus,
    @StringRes startLabel: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    CheckProgress(status)
    CheckButton(status, startLabel, onStart, onCancel)
}

/**
 * Announce a running check or an offline check status.
 *
 * Shows nothing when idle and online.
 *
 * @param status Plugin and step being checked, or an offline flag.
 */
@Composable
internal fun CheckProgress(status: PluginStatus) {
    val progress = status.checking
    val line = when {
        progress != null -> stringResource(
            R.string.health_progress,
            progress.pluginName,
            stringResource(progress.step.label)
        )

        status.offline -> stringResource(R.string.health_offline)

        else -> null
    }
    FoldRow(line) {
        Text(
            it,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.note
        )
    }
}

internal val HealthStep.label get() = when (this) {
    HealthStep.Code -> R.string.health_code
    HealthStep.Popular -> R.string.health_popular
    HealthStep.Latest -> R.string.health_latest
    HealthStep.Search -> R.string.search
    HealthStep.Novel -> R.string.health_novel
    HealthStep.Chapter -> R.string.health_chapter
    HealthStep.Cover -> R.string.health_cover
}

/**
 * Offer to start a check when idle or cancel an active check.
 *
 * @param status State that indicates whether a check is in progress.
 * @param startLabel String resource for starting a check.
 * @param onStart Action to run when no check is active.
 * @param onCancel Action to run when a check is active.
 */
@Composable
internal fun CheckButton(
    status: PluginStatus,
    @StringRes startLabel: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    val idle = status.checking == null
    MomijiButton(
        if (idle) onStart else onCancel,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    ) {
        Text(
            stringResource(
                if (idle) startLabel else R.string.plugins_cancel
            )
        )
    }
}

/**
 * Show a plugin's language with a colored health label if available.
 *
 * @param check Saved check, or null to show only a plugin's language.
 * @param language Display name of this plugin's language.
 */
@Composable
internal fun HealthNote(check: PluginCheck?, language: String) {
    val label = check?.state?.label()
    val tint = check?.state?.tint() ?: Color.Unspecified
    Text(
        buildAnnotatedString {
            if (label != null) {
                withStyle(SpanStyle(tint)) { append(label) }
                append(" · ")
            }
            append(language)
        },
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.note
    )
}

/**
 * Show when a plugin was last checked and what that check found.
 *
 * @param check Saved check, or null to leave this line out.
 */
@Composable
internal fun LastCheck(check: PluginCheck?) {
    if (check == null) return
    val time =
        DateFormat.getDateTimeInstance().format(Date(check.checkedAtMs))
    Text(
        stringResource(
            R.string.health_last_check,
            check.state.label(),
            time
        )
    )
}

/**
 * Name a plugin's overall health for a status line.
 *
 * @return Localized text for a working, warning or failed state.
 */
@Composable
@ReadOnlyComposable
internal fun HealthState.label() = stringResource(
    when (this) {
        HealthState.Working -> R.string.health_working
        HealthState.Warning -> R.string.health_warnings
        HealthState.Failed -> R.string.health_failed
    }
)

/**
 * Color a health label to convey its severity.
 *
 * @return Theme color for a working, warning or failed state.
 */
@Composable
@ReadOnlyComposable
internal fun HealthState.tint(): Color {
    val c = MomijiTheme.colors
    return when (this) {
        HealthState.Working -> c.action
        HealthState.Warning -> c.warning
        HealthState.Failed -> c.error
    }
}

/**
 * Name what happened in one step of a plugin check.
 *
 * @return Localized outcome text, including text for a skipped step.
 */
@Composable
@ReadOnlyComposable
internal fun HealthOutcome.label() = stringResource(
    when (this) {
        HealthOutcome.Working -> R.string.health_working
        HealthOutcome.Verification -> R.string.health_verification
        HealthOutcome.Blocked -> R.string.health_blocked
        HealthOutcome.Permission -> R.string.health_permission
        HealthOutcome.Unavailable -> R.string.site_error
        HealthOutcome.Broken -> R.string.source_error
        HealthOutcome.Skipped -> R.string.health_skipped
    }
)
