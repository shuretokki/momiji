package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.SpinnerSize
import io.github.shuretokki.momiji.library.EmptyKind
import io.github.shuretokki.momiji.library.KindChoice
import io.github.shuretokki.momiji.plugin.HostApprovalNeeded
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.ProblemNotice

/**
 * Show a catalog's request status and available recovery actions.
 *
 * @param status Display state shared with catalog announcements.
 * @param state Catalog query and source name.
 * @param actions Actions for loading and recovering a catalog.
 * @param recovery Extra actions for an empty default catalog.
 * @param choice Format filter, or null when hidden.
 */
@Composable
internal fun SourceFooter(
    status: CatalogStatus,
    state: SourceState,
    actions: SourceActions,
    recovery: @Composable (() -> Unit)?,
    choice: KindChoice?
) {
    when (status) {
        CatalogStatus.Skeleton -> Unit

        CatalogStatus.Loading -> Box(
            Modifier.fillMaxWidth().padding(Dimens.spaceLg),
            Alignment.Center
        ) { Spinner(size = SpinnerSize.Page) }

        is CatalogStatus.Failure -> ProblemNotice(
            status.error,
            state.sourceName,
            actions::retry,
            { allowed ->
                val req = status.error as? HostApprovalNeeded
                if (req != null) {
                    actions.answerHosts(req, allowed)
                }
            }
        )

        is CatalogStatus.Ready -> ReadyFooter(
            status,
            state.query,
            actions,
            recovery,
            choice
        )
    }
}

@Composable
private fun ReadyFooter(
    status: CatalogStatus.Ready,
    query: SourceQuery,
    actions: SourceActions,
    recovery: @Composable (() -> Unit)?,
    choice: KindChoice?
) = Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
    when (status) {
        CatalogStatus.Ready.Empty -> EmptySource(
            query,
            actions::retry,
            recovery
        )

        CatalogStatus.Ready.FilterEmpty,
        CatalogStatus.Ready.FilterEmptyWithMore -> if (choice != null) {
            EmptyKind { choice.onPick(null) }
        }

        CatalogStatus.Ready.Titles,
        CatalogStatus.Ready.TitlesWithMore,
        CatalogStatus.Ready.Scanning -> Unit
    }
    if (status.showLoadMore) {
        MomijiButton(
            stringResource(R.string.kind_load_more),
            actions::loadMore
        )
    }
}

@Composable
private fun EmptySource(
    query: SourceQuery,
    onRetry: () -> Unit,
    recovery: @Composable (() -> Unit)?
) {
    if (query.plainPopular) {
        EmptyNotice(
            R.drawable.ph_magnifying_glass,
            stringResource(R.string.health_empty),
            stringResource(R.string.health_empty_note)
        ) {
            MomijiButton(stringResource(R.string.retry), onRetry)
            recovery?.invoke()
        }
    } else {
        EmptyNotice(
            R.drawable.ph_magnifying_glass,
            stringResource(R.string.no_novels),
            stringResource(
                if (query.author.isEmpty()) {
                    R.string.no_novels_note
                } else {
                    R.string.no_author_novels_note
                }
            )
        )
    }
}
