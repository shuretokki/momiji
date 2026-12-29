package io.github.shuretokki.momiji.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageTitle
import io.github.shuretokki.momiji.design.PinnedPage
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.shared.Dimens

/**
 * List novels hidden from Home and offer to show each again.
 *
 * Show an empty message when there are no hidden novels.
 *
 * @param state Hidden novels and an action to restore each one.
 * @param onBack Action when a person taps Back.
 */
@Composable
internal fun HiddenNovelsScreen(
    state: HiddenNovelsState,
    onBack: () -> Unit
) {
    val list = rememberLazyListState()
    val title = stringResource(R.string.hidden_novels)
    PinnedPage(title, onBack, { list.headerOffset() }) { top ->
        LazyColumn(
            Modifier.fillMaxSize(),
            list,
            PaddingValues(bottom = Dimens.spaceMd)
        ) {
            item {
                val mod = top.padding(horizontal = Dimens.spaceMd)
                PageTitle(title, mod)
            }
            if (state.rows.isEmpty()) {
                item {
                    EmptyNotice(
                        R.drawable.solar_notebook_bookmark,
                        stringResource(R.string.shelf_empty),
                        stringResource(R.string.no_hidden_novels)
                    )
                }
            }
            keyedItems(state.rows, { it.key.toString() }) {
                HiddenNovelRow(it, Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun HiddenNovelRow(
    novel: HiddenNovelAction,
    modifier: Modifier = Modifier
) = PressRow(null, modifier) {
    Column(Modifier.weight(1f)) {
        Text(
            novel.name,
            color = MomijiTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.name
        )
        SettingNote(novel.sourceName)
    }
    MomijiButton(
        stringResource(R.string.show_again),
        novel.restore,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    )
}

internal class HiddenNovelsState(val rows: List<HiddenNovelAction>)

internal class HiddenNovelAction(
    val key: NovelKey,
    val name: String,
    val sourceName: String,
    val restore: () -> Unit
)
