package io.github.shuretokki.sonnet.browse.health

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.PluginStatus
import io.github.shuretokki.sonnet.browse.pluginCardRow
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthState
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.PluginCheck
import io.github.shuretokki.sonnet.shared.Dimens
import java.text.DateFormat
import java.util.Date

private const val UPSIDE_DOWN_DEG = 180f

/** Sum up one plugin's check, and open its steps on a tap. */
@Composable
internal fun HealthCard(
    check: PluginCheck?,
    status: PluginStatus,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth().pluginCardRow(first = true, last = true)
) {
    var open by rememberSaveable(check?.checkedAtMs) {
        val fine = check == null || check.state == HealthState.Working
        mutableStateOf(!fine)
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clickable(
                enabled = check != null,
                onClickLabel = stringResource(R.string.health_steps),
                role = Role.Button
            ) { open = !open }
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        Arrangement.spacedBy(Dimens.spaceMd),
        Alignment.CenterVertically
    ) {
        Summary(check, status, Modifier.weight(1f))
        if (check != null) {
            Icon(
                painterResource(R.drawable.ph_caret_down),
                null,
                Modifier.size(18.dp).rotate(
                    if (open) UPSIDE_DOWN_DEG else 0f
                ),
                SonnetTheme.colors.textSoft
            )
        }
        CheckButton(status, R.string.check, onStart, onCancel)
    }
    AnimatedVisibility(open && check != null) {
        check?.let { Steps(it) }
    }
}

@Composable
private fun Summary(
    check: PluginCheck?,
    status: PluginStatus,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val c = SonnetTheme.colors
    Text(
        check?.state?.label() ?: stringResource(R.string.health_never),
        color = check?.state?.tint() ?: c.text,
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

@Composable
private fun Steps(check: PluginCheck) =
    Column(Modifier.padding(bottom = Dimens.spaceSm)) {
        for (step in HealthStep.entries) {
            StepRow(
                step,
                check.results[step]
            )
        }
    }

@Composable
private fun StepRow(step: HealthStep, outcome: HealthOutcome?) = Row(
    Modifier.fillMaxWidth().heightIn(min = 40.dp)
        .padding(horizontal = Dimens.spaceMd),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    val (icon, tint) = mark(outcome)
    Icon(painterResource(icon), null, Modifier.size(20.dp), tint)
    Text(
        stringResource(step.label),
        Modifier.weight(1f),
        color = c.text,
        style = SonnetTheme.text.note
    )
    val note = when (outcome) {
        HealthOutcome.Working -> stringResource(R.string.health_working)
        HealthOutcome.Broken -> stringResource(R.string.health_unusable)
        null -> stringResource(R.string.health_skipped)
        else -> outcome.label()
    }
    Text(note, color = c.textSoft, style = SonnetTheme.text.note)
}

@Composable
@ReadOnlyComposable
private fun mark(outcome: HealthOutcome?): Pair<Int, Color> {
    @DrawableRes val icon: Int
    val tint: Color
    when (outcome) {
        HealthOutcome.Working -> {
            icon = R.drawable.ph_check_circle
            tint = SonnetTheme.colors.action
        }

        HealthOutcome.Skipped, null -> {
            icon = R.drawable.ph_minus
            tint = SonnetTheme.colors.textSoft
        }

        else -> {
            icon = R.drawable.ph_warning_circle
            tint = HealthState.Warning.tint()
        }
    }
    return icon to tint
}
