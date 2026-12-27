package io.github.shuretokki.sonnet.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.CoverBone
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.design.keyedItemsIndexed
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.library.ShelfHeading
import io.github.shuretokki.sonnet.library.TitleRow
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.routes.page
import io.github.shuretokki.sonnet.shared.Dimens

private const val WAITING_TILES = 3

/** Hold a place for novels while sources answer. */
@Composable
internal fun WaitingShelf() = Column {
    val note = stringResource(R.string.home_waiting)
    ShelfHeading(stringResource(R.string.picked_for_you))
    Row(
        Modifier.padding(horizontal = Dimens.spaceMd)
            .semantics { contentDescription = note },
        Arrangement.spacedBy(Dimens.spaceTile)
    ) {
        repeat(WAITING_TILES) {
            CoverBone(Modifier.weight(1f))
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
        .cardRow(first = true, last = true)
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
internal fun LazyListScope.titleShelf(
    rail: Popular,
    callbacks: HomeCallbacks,
    gap: Dp
) {
    val plugin = rail.plugin
    item(plugin.source.toString()) {
        ShelfHeading(
            stringResource(R.string.popular_on, plugin.name),
            Modifier.animateItem().padding(top = gap)
        ) { callbacks.onSource(plugin) }
    }
    keyedItemsIndexed(rail.novels, { _, link ->
        "title:${plugin.source}:${link.path.text}"
    }) { i, link ->
        val novel = link.page(plugin.source)
        TitleRow(
            link.name,
            onClick = { callbacks.shelf.onNovel(novel) },
            modifier = Modifier.animateItem()
                .padding(horizontal = Dimens.spaceMd)
                .cardRow(i == 0, i == rail.novels.lastIndex),
            hold = quickLook { callbacks.onPeek(novel, false) }
        )
    }
}
