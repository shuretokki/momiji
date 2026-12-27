package io.github.shuretokki.sonnet.browse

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
import io.github.shuretokki.sonnet.design.FinishSheet
import io.github.shuretokki.sonnet.design.FoldRow
import io.github.shuretokki.sonnet.design.LoadingBar
import io.github.shuretokki.sonnet.design.SonnetSheet
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun PluginSheet(
    close: () -> Unit,
    content: @Composable (FinishSheet) -> Unit
) = SonnetSheet(close) { end ->
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceMd)
            .padding(bottom = Dimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd)
    ) { content(end) }
}

@Composable
internal fun StatusLine(status: PluginStatus) {
    FoldRow(Unit.takeIf { status.busy }) { LoadingBar() }
    NoticeLine(status.notice)
}

@Composable
internal fun NoticeLine(notice: PluginNotice?) {
    Text(
        notice?.let { stringResource(it.text) } ?: return,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.note
    )
}
