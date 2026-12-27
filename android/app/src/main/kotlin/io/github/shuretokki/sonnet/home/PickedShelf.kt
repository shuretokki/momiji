package io.github.shuretokki.sonnet.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.library.CoverOrigin
import io.github.shuretokki.sonnet.library.Shelf
import io.github.shuretokki.sonnet.library.ShelfTile
import io.github.shuretokki.sonnet.library.SoftNote
import io.github.shuretokki.sonnet.routes.page

private const val PICKS_SHELF_KEY = "mixed"

/**
 * Add a shelf with reasons for each recommendation, if picks exist.
 *
 * @param picks Mixed recommendations in display order.
 * @param callbacks Actions for opening and previewing each pick.
 * @param origin Tracks which shelf supplies a cover transition.
 * @param afterContent Whether to add space above this shelf.
 */
internal fun LazyListScope.pickedShelf(
    picks: Suggestions,
    callbacks: HomeCallbacks,
    origin: CoverOrigin,
    afterContent: Boolean
) {
    if (picks.mixed.isEmpty()) return
    item(PICKS_SHELF_KEY) {
        Shelf(
            stringResource(R.string.picked_for_you),
            Modifier.animateItem().shelfGap(afterContent)
        ) {
            keyedItems(picks.mixed, { it.key.toString() }) {
                val novel = it.link.page(it.source)
                Box(Modifier.animateItem()) {
                    ShelfTile(
                        novel,
                        {
                            origin.set(PICKS_SHELF_KEY)
                            callbacks.shelf.onNovel(novel)
                        },
                        shares = origin.isFrom(PICKS_SHELF_KEY),
                        hold = quickLook {
                            callbacks.onPeek(novel, true)
                        }
                    ) { PickReasonLine(it) }
                }
            }
        }
    }
}

/**
 * Show a short reason below a recommended novel.
 *
 * Screen readers get a sentence.
 *
 * @param offer Novel with its reason and source name.
 */
@Composable
private fun PickReasonLine(offer: Offer) {
    val plugin = offer.plugin.name
    val (short, full) = when (val reason = offer.reason) {
        is PickReason.Read ->
            reason.genre to
                stringResource(R.string.because_you_read, reason.genre)

        PickReason.Different ->
            stringResource(R.string.surprise) to
                stringResource(R.string.something_different)

        PickReason.Popular ->
            plugin to stringResource(R.string.popular_on, plugin)
    }
    SoftNote(short, Modifier.semantics { contentDescription = full })
}
