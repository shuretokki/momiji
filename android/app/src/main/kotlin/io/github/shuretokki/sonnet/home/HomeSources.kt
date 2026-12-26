package io.github.shuretokki.sonnet.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.HomeCallbacks
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.pluginCardRow
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.library.ShelfHeading
import io.github.shuretokki.sonnet.library.TitleRow
import io.github.shuretokki.sonnet.navigation.page
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.shared.Dimens

private const val WAITING_TILES = 3
private const val COVER_RATIO = 2f / 3f

/** Hold a place for novels while sources answer. */
@Composable
internal fun WaitingShelf() = Column {
    val note = stringResource(R.string.home_waiting)
    ShelfHeading(stringResource(R.string.new_to_you))
    Row(
        Modifier.padding(horizontal = Dimens.spaceMd)
            .semantics { contentDescription = note },
        Arrangement.spacedBy(12.dp)
    ) {
        repeat(WAITING_TILES) {
            Box(
                Modifier.weight(1f).aspectRatio(COVER_RATIO).background(
                    SonnetTheme.colors.card,
                    SonnetTheme.shapes.medium
                )
            )
        }
    }
}

/** Name sources that failed, and offer to ask them again. */
@Composable
internal fun MissingSources(
    names: String,
    count: Int,
    onRetry: () -> Unit
) = Row(
    Modifier.padding(Dimens.spaceMd).fillMaxWidth()
        .pluginCardRow(first = true, last = true)
        .padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    Text(
        pluralStringResource(
            R.plurals.home_missing,
            count,
            names
        ),
        Modifier.weight(1f),
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
    SonnetButton(
        stringResource(R.string.retry),
        onRetry,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    )
}

/** List popular novels of a source that has no covers. */
@Composable
internal fun TitleShelf(
    rail: Popular,
    callbacks: HomeCallbacks,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val plugin = rail.plugin
    ShelfHeading(
        stringResource(R.string.popular_on, plugin.name),
        onMore = { callbacks.onSource(plugin) }
    )
    Column(Modifier.padding(horizontal = Dimens.spaceMd)) {
        for ((i, link) in rail.novels.withIndex()) {
            val novel = link.page(plugin.source)
            TitleRow(
                link.name,
                Modifier.pluginCardRow(
                    i == 0,
                    i == rail.novels.lastIndex
                ),
                quickLook { callbacks.onPeek(novel) }
            ) { callbacks.shelf.onNovel(novel) }
        }
    }
}
