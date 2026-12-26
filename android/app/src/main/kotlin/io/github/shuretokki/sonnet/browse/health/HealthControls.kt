package io.github.shuretokki.sonnet.browse.health

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.PluginStatus
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthState
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.PluginCheck
import java.text.DateFormat
import java.util.Date

private val WARN_ON_DARK = Color(0xfff0c065)
private val WARN_ON_LIGHT = Color(0xff855700)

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

@Composable
@ReadOnlyComposable
internal fun HealthState.label() = stringResource(
    when (this) {
        HealthState.Working -> R.string.health_working
        HealthState.Warning -> R.string.health_warnings
        HealthState.Failed -> R.string.health_failed
    }
)

@Composable
@ReadOnlyComposable
internal fun HealthState.tint(): Color {
    val c = SonnetTheme.colors
    val warn = if (c.dark) WARN_ON_DARK else WARN_ON_LIGHT
    return when (this) {
        HealthState.Working -> c.action
        HealthState.Warning -> warn
        HealthState.Failed -> MaterialTheme.colorScheme.error
    }
}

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
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}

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

@Composable
internal fun CheckButton(
    status: PluginStatus,
    @StringRes startLabel: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    val idle = status.checking == null
    SonnetButton(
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

        else -> return
    }
    Text(
        line,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}

internal val HealthStep.label get() = when (this) {
    HealthStep.Code -> R.string.health_code
    HealthStep.Popular -> R.string.health_popular
    HealthStep.Latest -> R.string.health_latest
    HealthStep.Search -> R.string.health_search
    HealthStep.Novel -> R.string.health_novel
    HealthStep.Chapter -> R.string.health_chapter
    HealthStep.Cover -> R.string.health_cover
}
