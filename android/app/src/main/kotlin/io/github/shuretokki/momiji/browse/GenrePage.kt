package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageTitle
import io.github.shuretokki.momiji.design.PinnedPage
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.coverPicture
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.LabeledCover
import io.github.shuretokki.momiji.source.LabeledName
import io.github.shuretokki.momiji.source.LabeledNote
import io.github.shuretokki.momiji.source.TitleLabelPlace
import io.github.shuretokki.momiji.source.titleLabels

/**
 * Show all genre labels or titles that match one label.
 *
 * If local metadata has no matches, offer installed sources.
 *
 * @param genres Groups with metadata from installed sources.
 * @param name Selected genre, or null to show all genres.
 * @param actions Links to genre titles, details, and source catalogs.
 * @param onBack Leaves this page.
 */
@Composable
internal fun GenrePage(
    genres: GenreGroups,
    name: String?,
    actions: GenreActions,
    onBack: () -> Unit
) {
    val list = rememberLazyListState()
    val title = name ?: stringResource(R.string.browse_genres)
    val known = genres.groups
    val rows = genres.titles(name)
    PinnedPage(title, onBack, { list.headerOffset() }) { top ->
        LazyColumn(Modifier.fillMaxSize(), list) {
            item {
                PageTitle(
                    title,
                    top.padding(horizontal = Dimens.spaceMd)
                )
            }
            if (name == null && known.isNotEmpty()) {
                keyedItems(known, { it.name }) { genre ->
                    PressRow({ actions.onGenre(genre.name) }) {
                        Text(
                            genre.name,
                            color = MomijiTheme.colors.text,
                            style = MomijiTheme.text.name
                        )
                    }
                }
            } else if (rows.isEmpty()) {
                item { GenreNotice(actions.onSources) }
            } else {
                keyedItems(rows, { it.key.toString() }) { novel ->
                    GenreTitle(novel) { actions.onTitle(novel) }
                }
            }
        }
    }
}

/**
 * Open destinations linked from genre pages.
 *
 * @property onGenre Opens a group's matching titles.
 * @property onTitle Opens a matching title's details.
 * @property onSources Opens installed sources.
 */
internal class GenreActions(
    val onGenre: (String) -> Unit,
    val onTitle: (NovelRecord) -> Unit,
    val onSources: () -> Unit
)

@Composable
private fun GenreTitle(title: NovelRecord, onClick: () -> Unit) =
    PressRow(onClick) {
        val labels = titleLabels(title.kind, TitleLabelPlace.Row)
        LabeledCover(labels) {
            Cover(
                title.coverPicture(),
                title.name,
                Modifier.width(CoverSize.line)
            )
        }
        Column(Modifier.weight(1f)) {
            LabeledName(
                title.name,
                labels,
                MomijiTheme.text.name,
                maxLines = 2
            )
            LabeledNote(labels, hasChapter = false) {
                Text(
                    title.sourceName,
                    color = MomijiTheme.colors.textSoft,
                    style = MomijiTheme.text.note
                )
            }
        }
    }
