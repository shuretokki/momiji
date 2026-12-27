package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.PlainWeight
import io.github.shuretokki.sonnet.design.RecoloredTheme
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.shared.Dimens

internal val sampleTopInset: Dp
    @Composable get() = RowSize.touch + Dimens.spaceSm * 2 +
        WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()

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

@Composable
internal fun ReaderSample(
    settings: ReaderSettings,
    topInset: Dp,
    peekHeight: Dp,
    onBack: () -> Unit
) {
    val app = SonnetTheme.colors
    val colors = settings.colors(app)
    val chapter = sampleChapter()
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    SystemBars(hidden = false, dark = colors.dark, darkAfter = app.dark)
    RecoloredTheme(colors) {
        Box(Modifier.fillMaxSize().background(colors.page)) {
            PlainWeight {
                val style = readingStyle(settings)
                LazyColumn(
                    Modifier.fillMaxSize().padding(top = topInset),
                    contentPadding = PaddingValues(
                        bottom = peekHeight +
                            safe.calculateBottomPadding()
                    )
                ) {
                    item { ChapterTitle(chapter, "", settings, style) }
                    blocks(chapter, settings, style)
                }
            }
            SonnetIconButton(
                R.drawable.ph_arrow_left,
                stringResource(R.string.back),
                onBack,
                Modifier.statusBarsPadding()
                    .displayCutoutPadding().padding(Dimens.spaceSm),
                mirrorInRtl = true
            )
        }
    }
}
