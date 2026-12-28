package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.momiji.design.FinishSheet
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.LoadingBar
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show plugin management content in a scrollable sheet.
 *
 * @param close Action that dismisses this sheet.
 * @param content Sheet contents with a callback to run an action
 *     before dismissal.
 */
@Composable
internal fun PluginSheet(
    close: () -> Unit,
    content: @Composable (FinishSheet) -> Unit
) = MomijiSheet(close) { end ->
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceMd)
            .padding(bottom = Dimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd)
    ) { content(end) }
}

/**
 * Show a loading bar for pending operations and any plugin notice.
 *
 * @param status Pending operations and notice to show, if present.
 */
@Composable
internal fun StatusLine(status: PluginStatus) {
    FoldRow(Unit.takeIf { status.busy }) { LoadingBar() }
    NoticeLine(status.notice)
}

/**
 * Announce a plugin problem without moving focus.
 *
 * @param notice Message to show, or null to omit this line.
 */
@Composable
internal fun NoticeLine(notice: PluginNotice?) {
    Text(
        notice?.let { stringResource(it.text) } ?: return,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MomijiTheme.colors.text,
        style = MomijiTheme.text.note
    )
}
