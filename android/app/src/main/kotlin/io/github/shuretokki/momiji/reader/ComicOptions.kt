package io.github.shuretokki.momiji.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ChoiceSetting
import io.github.shuretokki.momiji.design.StepSetting
import io.github.shuretokki.momiji.design.Steps
import io.github.shuretokki.momiji.reader.comic.ComicSettings
import io.github.shuretokki.momiji.reader.comic.comicDimPercent
import io.github.shuretokki.momiji.reader.comic.comicGapDp
import io.github.shuretokki.momiji.reader.comic.comicWidthPercent

private const val STEP_PERCENT = 5
private const val GAP_STEP_DP = 4

/**
 * Edit comic picture settings without changing novel settings.
 *
 * @param comic Comic preferences shown by these controls.
 * @param onEdit Applies an edit to saved reader preferences.
 */
@Composable
internal fun ComicOptions(comic: ComicSettings, onEdit: ReaderEdit) {
    val res = LocalResources.current
    StepSetting(
        stringResource(R.string.comic_page_width),
        Steps(comic.widthPercent, comicWidthPercent, STEP_PERCENT) {
            res.getString(R.string.comic_percent, it)
        }
    ) { width ->
        onEdit { it.copy(comic = it.comic.copy(widthPercent = width)) }
    }
    StepSetting(
        stringResource(R.string.comic_picture_gap),
        Steps(comic.gapDp, comicGapDp, GAP_STEP_DP) {
            res.getString(R.string.comic_distance, it)
        }
    ) { gap -> onEdit { it.copy(comic = it.comic.copy(gapDp = gap)) } }
    ChoiceSetting(
        R.string.comic_color,
        R.array.comic_colors,
        comic.color
    ) { color ->
        onEdit { it.copy(comic = it.comic.copy(color = color)) }
    }
    StepSetting(
        stringResource(R.string.comic_dim),
        Steps(comic.dimPercent, comicDimPercent, STEP_PERCENT) {
            res.getString(R.string.comic_percent, it)
        }
    ) { dim ->
        onEdit { it.copy(comic = it.comic.copy(dimPercent = dim)) }
    }
}
