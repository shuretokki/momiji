package io.github.shuretokki.sonnet.browse.health

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.PluginStatus
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.PluginCheck
import io.github.shuretokki.sonnet.shared.Dimens
import java.text.DateFormat
import java.util.Date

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
internal fun CheckControls(
    status: PluginStatus,
    @StringRes startLabel: Int,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    val progress = status.checking
    if (progress != null) {
        Text(
            stringResource(
                R.string.health_progress,
                progress.pluginName,
                stringResource(progress.step.label)
            ),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = SonnetTheme.colors.text
        )
        TextButton(onCancel) {
            Text(stringResource(R.string.plugins_cancel))
        }
    } else {
        TextButton(onStart) { Text(stringResource(startLabel)) }
    }
    if (status.offline) {
        Text(
            stringResource(R.string.health_offline),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

private val HealthStep.label get() = when (this) {
    HealthStep.Code -> R.string.health_code
    HealthStep.Popular -> R.string.popular
    HealthStep.Novel -> R.string.open_novel
    HealthStep.Chapter -> R.string.health_chapter
    HealthStep.Cover -> R.string.health_cover
}
