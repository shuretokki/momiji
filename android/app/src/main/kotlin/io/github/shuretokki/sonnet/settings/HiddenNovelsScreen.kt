package io.github.shuretokki.sonnet.settings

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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageTitle
import io.github.shuretokki.sonnet.design.PinnedPage
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.SettingNote
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.headerOffset
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.shared.Dimens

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
                        R.drawable.ph_books,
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
            color = SonnetTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.name
        )
        SettingNote(novel.sourceName)
    }
    SonnetButton(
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
