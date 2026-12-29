package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.google.mlkit.common.MlKitException
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MenuSetting
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.shared.Dimens
import java.util.Locale

/**
 * Offer translation only for novel text in the visible chapter.
 *
 * @param state Loaded reader content and typography.
 * @param place Current position in a strip of chapters.
 */
@Composable
internal fun TranslationControl(
    state: ReaderState,
    place: LazyListState
) {
    val settings = state.settings
    val strip = state.strip
    if (settings == null || strip == null) return
    val chapter by remember(strip, place) {
        derivedStateOf {
            strip.spot(place.firstVisibleItemIndex).chapter
        }
    }
    val available = remember(chapter) {
        chapter.blocks.any {
            it is ChapterBlock.Paragraph ||
                it is ChapterBlock.Heading ||
                it is ChapterBlock.Quote
        }
    }
    if (!available) return
    var shown by remember(chapter.path) { mutableStateOf<Spot?>(null) }
    MomijiButton(
        stringResource(R.string.translate_chapter),
        { shown = strip.spot(place.firstVisibleItemIndex) },
        Modifier.fillMaxWidth(),
        ButtonLook.Quiet
    )
    shown?.let { spot ->
        MomijiSheet({ shown = null }) { end ->
            TranslationSheet(spot, settings) { end {} }
        }
    }
}

private class TranslationState {
    var target by mutableStateOf(
        PassageLanguage.entries.find {
            Locale.forLanguageTag(it.tag).language ==
                Locale.getDefault().language
        } ?: PassageLanguage.English
    )
    var source by mutableStateOf(
        if (target == PassageLanguage.English) {
            PassageLanguage.Japanese
        } else {
            PassageLanguage.English
        }
    )
    var working by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var progress by mutableIntStateOf(0)
    var result by mutableStateOf<ReadyChapter?>(null)

    suspend fun start(chapter: ReadyChapter) {
        failed = false
        progress = 0
        try {
            result = translateChapter(chapter, source, target) {
                progress = it
            }
        } catch (_: MlKitException) {
            failed = true
        } finally {
            working = false
        }
    }
}

@Composable
private fun TranslationSheet(
    spot: Spot,
    settings: ReaderSettings,
    close: () -> Unit
) {
    val state = remember(spot.chapter.path) { TranslationState() }
    val result = state.result
    if (result != null) {
        TranslationResult(spot, result, settings, close)
        return
    }
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceSm),
        Alignment.CenterHorizontally
    ) {
        Text(spot.chapter.title, style = MomijiTheme.text.heading)
        if (state.working) {
            LaunchedEffect(state) { state.start(spot.chapter) }
            val total = spot.chapter.blocks.size
            TranslationProgress(state.progress, total)
        } else {
            TranslationOptions(state)
        }
        MomijiButton(
            stringResource(R.string.plugins_cancel),
            close,
            look = ButtonLook.Plain
        )
        if (!state.working) {
            Text(
                stringResource(R.string.translate_terms),
                style = MomijiTheme.text.label
            )
        }
    }
}

@Composable
private fun TranslationProgress(current: Int, total: Int) {
    val message = if (current == 0) {
        stringResource(R.string.translate_wait)
    } else {
        stringResource(R.string.translate_progress, current, total)
    }
    Text(message)
}

@Composable
private fun TranslationOptions(state: TranslationState) = Column(
    Modifier.fillMaxWidth(),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val from = stringResource(R.string.translate_source)
    val to = stringResource(R.string.translate_target)
    LanguageMenu(from, state.source) {
        state.source = it
    }
    LanguageMenu(to, state.target) {
        state.target = it
    }
    Text(stringResource(R.string.translate_consent))
    if (state.failed) Text(stringResource(R.string.translate_error))
    val action = if (state.failed) {
        R.string.retry
    } else {
        R.string.translate_action
    }
    MomijiButton(
        if (state.source == state.target) {
            null
        } else {
            { state.working = true }
        },
        Modifier.fillMaxWidth()
    ) {
        Text(stringResource(action))
    }
}

@Composable
private fun LanguageMenu(
    title: String,
    selected: PassageLanguage,
    pick: (PassageLanguage) -> Unit
) = MenuSetting(title, selected.label) { close ->
    MenuRows(PassageLanguage.entries) { language ->
        MenuRow(
            language.label,
            {
                pick(language)
                close()
            },
            selected == language
        )
    }
}

private enum class TranslationView(val label: Int) {
    Chapter(R.string.translate_full),
    Paired(R.string.translate_pairs),
    Original(R.string.translate_original)
}

@Composable
private fun TranslationViewMenu(
    view: TranslationView,
    pick: (TranslationView) -> Unit
) = MenuSetting(
    stringResource(R.string.translate_layout),
    stringResource(view.label)
) { close ->
    MenuRows(TranslationView.entries) { choice ->
        MenuRow(
            stringResource(choice.label),
            {
                pick(choice)
                close()
            },
            choice == view
        )
    }
}

@Composable
private fun TranslationResult(
    spot: Spot,
    translated: ReadyChapter,
    settings: ReaderSettings,
    close: () -> Unit
) {
    var view by remember { mutableStateOf(TranslationView.Chapter) }
    val original = view == TranslationView.Original
    val start = (spot.item - FIRST_CHAPTER_BLOCK_INDEX)
        .coerceIn(0, translated.blocks.lastIndex)
    val scroll = rememberLazyListState(start)
    val style = readingStyle(settings)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TranslationViewMenu(view) { next ->
            if (next != view) {
                scroll.requestScrollToItem(scroll.firstVisibleItemIndex)
                view = next
            }
        }
        if (!original) {
            Image(
                painterResource(R.drawable.google_translate),
                stringResource(R.string.translate_badge),
                Modifier.background(Color.White).padding(Dimens.spaceXs)
                    .shapeHeight(Dimens.spaceMd)
            )
        }
        LazyColumn(Modifier.weight(1f), scroll) {
            val shown = if (original) spot.chapter else translated
            val pair = spot.chapter.takeIf {
                view == TranslationView.Paired
            }
            blocks(shown, settings, style, original = pair)
        }
        MomijiButton(stringResource(R.string.verify_done), close)
    }
}
