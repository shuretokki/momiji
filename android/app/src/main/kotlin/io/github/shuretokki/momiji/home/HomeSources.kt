package io.github.shuretokki.momiji.home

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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.CoverBone
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.design.keyedItemsIndexed
import io.github.shuretokki.momiji.design.quickLook
import io.github.shuretokki.momiji.library.ShelfHeading
import io.github.shuretokki.momiji.library.TitleRow
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.routes.page
import io.github.shuretokki.momiji.shared.Dimens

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

/**
 * Name failed sources and offer one action to retry those sources.
 *
 * @param names Joined display names of failed sources.
 * @param count Number of failed sources for plural wording.
 * @param onRetry Action to run when a reader presses Retry.
 */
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
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.note
    )
    MomijiButton(
        stringResource(R.string.retry),
        onRetry,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    )
}

/**
 * List popular novels of a source that has no covers.
 *
 * @param rail Source and links to show, in display order.
 * @param callbacks Source link and actions to open or preview novels.
 * @param afterContent Whether to add space above this section.
 */
internal fun LazyListScope.titleShelf(
    rail: Popular,
    callbacks: HomeCallbacks,
    afterContent: Boolean
) {
    val plugin = rail.plugin
    item(plugin.source.toString()) {
        ShelfHeading(
            stringResource(R.string.popular_on, plugin.name),
            Modifier.animateItem().shelfGap(afterContent)
        ) { callbacks.onSource(plugin) }
    }
    keyedItemsIndexed(rail.novels, { _, link ->
        "title:${plugin.source}:${link.path.text}"
    }) { i, link ->
        val novel = link.page(plugin.source)
        TitleRow(
            link.name,
            link.kind ?: TitleKind.Novel,
            onClick = { callbacks.shelf.onNovel(novel) },
            modifier = Modifier.animateItem()
                .padding(horizontal = Dimens.spaceMd)
                .cardRow(i == 0, i == rail.novels.lastIndex),
            hold = quickLook { callbacks.onPeek(novel, false) }
        )
    }
}
