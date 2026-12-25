package io.github.shuretokki.sonnet.browse.health

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.PluginStatus
import io.github.shuretokki.sonnet.design.QuietButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.PluginCheck
import io.github.shuretokki.sonnet.shared.Dimens
import java.text.DateFormat
import java.util.Date

private val WARN_ON_DARK = Color(0xfff0c065)
private val WARN_ON_LIGHT = Color(0xff855700)

@Composable
internal fun HealthLabel(check: PluginCheck?) {
    if (check == null || check.outcome == HealthOutcome.Working) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        Icon(
            painterResource(android.R.drawable.ic_dialog_alert),
            null,
            Modifier.size(16.dp),
            SonnetTheme.colors.text
        )
        Text(check.label(), style = SonnetTheme.text.note)
    }
}

@Composable
internal fun LastCheck(check: PluginCheck?) {
    if (check == null) return
    val time =
        DateFormat.getDateTimeInstance().format(Date(check.checkedAtMs))
    Text(
        stringResource(R.string.health_last_check, check.label(), time)
    )
}

@Composable
@ReadOnlyComposable
private fun PluginCheck.label(): String {
    val res = when (outcome) {
        HealthOutcome.Working -> R.string.health_working
        HealthOutcome.MissingCover -> R.string.health_no_cover
        HealthOutcome.Verification -> R.string.health_verification
        HealthOutcome.Blocked -> R.string.health_blocked
        HealthOutcome.Permission -> R.string.health_permission
        HealthOutcome.Unavailable -> R.string.site_error
        HealthOutcome.Broken -> R.string.health_broken
    }
    return if (outcome == HealthOutcome.Broken) {
        stringResource(
            res,
            stringResource((step ?: HealthStep.Code).label)
        )
    } else {
        stringResource(res)
    }
}

@Composable
internal fun HealthNote(check: PluginCheck?, language: String) {
    val c = SonnetTheme.colors
    val warn = if (c.dark) WARN_ON_DARK else WARN_ON_LIGHT
    val tint = if (check?.outcome == HealthOutcome.Working) {
        c.action
    } else {
        warn
    }
    val label = check?.label()
    Text(
        buildAnnotatedString {
            if (label != null) {
                withStyle(SpanStyle(tint)) { append(label) }
                append(" · ")
            }
            append(language)
        },
        color = c.textSoft,
        style = SonnetTheme.text.note
    )
}

@Composable
internal fun HealthRow(
    check: PluginCheck?,
    status: PluginStatus,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().heightIn(min = 60.dp)
        .padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    val working = check?.outcome == HealthOutcome.Working
    Icon(
        painterResource(
            if (working) {
                R.drawable.ph_check_circle
            } else {
                R.drawable.ph_warning_circle
            }
        ),
        null,
        Modifier.size(22.dp),
        if (working) c.action else c.textSoft
    )
    Column(Modifier.weight(1f)) {
        Text(
            check?.label() ?: stringResource(R.string.health_never),
            color = if (working) c.action else c.text,
            style = SonnetTheme.text.body
        )
        check?.let {
            Text(
                DateFormat.getDateTimeInstance(
                    DateFormat.MEDIUM,
                    DateFormat.SHORT
                ).format(Date(it.checkedAtMs)),
                color = c.textSoft,
                style = SonnetTheme.text.note
            )
        }
        CheckProgress(status)
    }
    CheckButton(status, R.string.check, onStart, onCancel)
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
    QuietButton(if (idle) onStart else onCancel) {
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

private val HealthStep.label get() = when (this) {
    HealthStep.Code -> R.string.health_code
    HealthStep.Popular -> R.string.popular
    HealthStep.Novel -> R.string.open_novel
    HealthStep.Chapter -> R.string.health_chapter
    HealthStep.Cover -> R.string.health_cover
}
