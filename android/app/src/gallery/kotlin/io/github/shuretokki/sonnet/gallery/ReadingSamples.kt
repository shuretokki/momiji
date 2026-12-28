package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.FontSetting
import io.github.shuretokki.sonnet.design.LinkSetting
import io.github.shuretokki.sonnet.design.SettingGroup
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.shapeHeight
import io.github.shuretokki.sonnet.reader.Backgrounds
import io.github.shuretokki.sonnet.reader.ComicOptions
import io.github.shuretokki.sonnet.reader.ComicPreview
import io.github.shuretokki.sonnet.reader.ReaderSettings
import io.github.shuretokki.sonnet.reader.comic.ComicColor
import io.github.shuretokki.sonnet.reader.comic.ComicSettings

private val COMIC_PREVIEW_HEIGHT_DP = 144.dp
private const val SAMPLE_WIDTH_PERCENT = 70
private const val SAMPLE_GAP_DP = 16
private const val SAMPLE_DIM_PERCENT = 40

internal val readingSamples = listOf(
    Sample(
        "Backgrounds",
        "Page and text colors for reading. The last one is a " +
            "person's own pair."
    ) {
        var settings by remember { mutableStateOf(ReaderSettings()) }
        Backgrounds(
            settings,
            SonnetTheme.colors,
            onEdit = { edit -> settings = edit(settings) }
        )
    },
    Sample(
        "FontSetting",
        "Any place that offers a font. Each name shows its own letters."
    ) {
        var settings by remember { mutableStateOf(ReaderSettings()) }
        SettingGroup("Text") {
            FontSetting(settings.font, forInterface = false) {
                settings = settings.copy(font = it)
            }
        }
    },
    Sample(
        "Comic sheet, default",
        "Pictures start at full width with no gap or dimming."
    ) { ComicSheetSample(ComicSettings()) },
    Sample(
        "Comic sheet, adjusted",
        "Adjust width, spacing, color, or dimming over two pictures."
    ) {
        ComicSheetSample(
            ComicSettings(
                SAMPLE_WIDTH_PERCENT,
                SAMPLE_GAP_DP,
                ComicColor.Black,
                SAMPLE_DIM_PERCENT
            )
        )
    }
)

@Composable
private fun ComicSheetSample(comic: ComicSettings) {
    var settings by remember {
        mutableStateOf(ReaderSettings(comic = comic))
    }
    Column {
        ComicPreview(
            settings.comic,
            Modifier.fillMaxWidth().shapeHeight(COMIC_PREVIEW_HEIGHT_DP)
        )
        ComicOptions(settings.comic) { settings = it(settings) }
        LinkSetting(stringResource(R.string.all_comic_settings), {})
    }
}
