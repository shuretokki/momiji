package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageBack
import io.github.shuretokki.momiji.design.PlainWeight
import io.github.shuretokki.momiji.design.RecoloredTheme
import io.github.shuretokki.momiji.plugin.ChapterPath

/**
 * Preview novel text and colors without loading a chapter.
 *
 * @param settings Style and page colors to preview.
 * @param insets Space for navigation above and a sheet below.
 * @param onBack Leaves this preview on Back.
 */
@Composable
internal fun ReaderSample(
    settings: ReaderSettings,
    insets: PaddingValues,
    onBack: () -> Unit
) {
    val app = MomijiTheme.colors
    val colors = settings.colors(app)
    SystemBars(hidden = false, dark = colors.dark, darkAfter = app.dark)
    RecoloredTheme(colors) {
        Box(Modifier.fillMaxSize().background(colors.page)) {
            PlainWeight {
                NovelPreview(settings, insets)
            }
            PageBack(
                onBack,
                Modifier.statusBarsPadding().displayCutoutPadding()
            )
        }
    }
}

@Composable
private fun NovelPreview(
    settings: ReaderSettings,
    insets: PaddingValues
) {
    val chapter = sampleChapter()
    val style = readingStyle(settings)
    LazyColumn(
        Modifier.fillMaxSize()
            .padding(top = insets.calculateTopPadding()),
        contentPadding = PaddingValues(
            bottom = insets.calculateBottomPadding()
        )
    ) {
        item { ChapterTitle(chapter, "", settings, style) }
        blocks(chapter, settings, style, ChapterPictures({}))
    }
}

@Composable
private fun sampleChapter(): ReadyChapter {
    val title = stringResource(R.string.reader_sample_title)
    val text = stringResource(R.string.reader_sample_text)
    return remember(title, text) {
        ReadyChapter(
            ChapterPath("sample"),
            title,
            text.split("\n\n").map {
                ChapterBlock.Paragraph(AnnotatedString(it.trim()))
            }
        )
    }
}
