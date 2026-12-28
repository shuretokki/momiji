package io.github.shuretokki.momiji.browse

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.FadeMark
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.TurnCaret
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.plugin.HealthOutcome
import io.github.shuretokki.momiji.plugin.HealthState
import io.github.shuretokki.momiji.plugin.HealthStep
import io.github.shuretokki.momiji.plugin.PluginCheck
import io.github.shuretokki.momiji.shared.Dimens
import java.text.DateFormat
import java.util.Date

/**
 * Sum up one plugin's check, and open its steps on a tap.
 *
 * Steps open by default for a check with warnings or failures.
 *
 * @param check Saved check, or null before any result is available.
 * @param status Current check progress and connectivity status.
 * @param onStart Action that starts a check for this plugin.
 * @param onCancel Action that stops a running check.
 * @param modifier Layout for this card.
 */
@Composable
internal fun HealthCard(
    check: PluginCheck?,
    status: PluginStatus,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth().cardRow(first = true, last = true)
) {
    var open by rememberSaveable(check?.checkedAtMs) {
        val fine = check == null || check.state == HealthState.Working
        mutableStateOf(!fine)
    }
    PressRow(
        { open = !open }.takeIf { check != null },
        Modifier.heightIn(min = RowSize.tall),
        PressRowLayout.Spaced,
        RowPress(stringResource(R.string.health_steps))
    ) {
        Summary(check, status, Modifier.weight(1f))
        FadeMark(Unit.takeIf { check != null }) {
            TurnCaret(open, Modifier.size(IconSize.medium))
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
    val c = MomijiTheme.colors
    Text(
        check?.state?.label() ?: stringResource(R.string.health_never),
        color = check?.state?.tint() ?: c.text,
        style = MomijiTheme.text.name
    )
    check?.let {
        Text(
            DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM,
                DateFormat.SHORT
            ).format(Date(it.checkedAtMs)),
            color = c.textSoft,
            style = MomijiTheme.text.note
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
    Modifier.fillMaxWidth().heightIn(min = RowSize.chip)
        .padding(horizontal = Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceTile),
    Alignment.CenterVertically
) {
    val c = MomijiTheme.colors
    val (icon, tint) = mark(outcome)
    Icon(
        painterResource(icon),
        null,
        Modifier.size(IconSize.medium),
        tint
    )
    Text(
        stringResource(step.label),
        Modifier.weight(1f),
        color = c.text,
        style = MomijiTheme.text.note
    )
    val note = when (outcome) {
        HealthOutcome.Broken -> stringResource(R.string.health_unusable)
        null -> stringResource(R.string.health_skipped)
        else -> outcome.label()
    }
    Text(note, color = c.textSoft, style = MomijiTheme.text.note)
}

@Composable
@ReadOnlyComposable
private fun mark(outcome: HealthOutcome?): Pair<Int, Color> {
    @DrawableRes val icon: Int
    val tint: Color
    when (outcome) {
        HealthOutcome.Working -> {
            icon = R.drawable.solar_check_circle
            tint = MomijiTheme.colors.action
        }

        HealthOutcome.Skipped, null -> {
            icon = R.drawable.solar_minus
            tint = MomijiTheme.colors.textSoft
        }

        else -> {
            icon = R.drawable.solar_danger_circle
            tint = HealthState.Warning.tint()
        }
    }
    return icon to tint
}
