package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.common.MlKitException
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MenuSetting
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageChip
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.SpinnerSize
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.design.SwitchSetting
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.shared.Dimens
import java.util.Locale

/**
 * Open chapter actions without changing reading position.
 *
 * @param spot Visible chapter and position at menu selection.
 * @param settings Typography for translated text.
 * @param links Open title details or save a novel illustration.
 * @param session Keep this sheet in memory while a reader rotates.
 */
@Composable
internal fun TranslationControl(
    spot: Spot,
    settings: ReaderSettings,
    links: ReaderLinks,
    session: TranslationSession = viewModel { TranslationSession() }
) {
    AnchoredMenu({ open ->
        MomijiButton(
            stringResource(R.string.translate_menu),
            open,
            look = ButtonLook.Quiet,
            size = ButtonSize.Compact
        )
    }, title = spot.chapter.title) { close ->
        val translate = R.string.translate_chapter
        MenuRows(listOf(translate, R.string.open_novel)) { id ->
            MenuRow(stringResource(id), {
                close()
                if (id == translate) {
                    session.shown = TranslationState(spot)
                } else {
                    links.onNovel()
                }
            })
        }
    }
    val state = session.shown
    if (state != null && state.spot.chapter.path == spot.chapter.path) {
        MomijiSheet({ session.shown = null }) { end ->
            val error = stringResource(R.string.translate_error)
            SpokenStatus(error.takeIf { state.failed }.orEmpty())
            TranslationSheet(state, settings, links.onSave) { end {} }
        }
    }
}

internal class TranslationSession : ViewModel() {
    var shown by mutableStateOf<TranslationState?>(null)
}

internal class TranslationState(val spot: Spot) {
    var view by mutableStateOf(TranslationView.Chapter)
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
    val languages: String
        get() = "${source.label} → ${target.label}"
    var working by mutableStateOf(false)
    var mobile by mutableStateOf(false)
    val packHint: Int
        get() = if (mobile) {
            R.string.translate_wait_mobile
        } else {
            R.string.translate_wait
        }
    var failed by mutableStateOf(false)
    var progress by mutableIntStateOf(0)
    var result by mutableStateOf<ReadyChapter?>(null)

    /** Translate this chapter and reset mobile permission on exit. */
    suspend fun start() {
        val chapter = spot.chapter
        failed = false
        progress = 0
        try {
            result = translateChapter(chapter, source, target, mobile) {
                progress = it
            }
            failed = result == null
        } catch (_: MlKitException) {
            failed = true
        } finally {
            mobile = false
            working = false
        }
    }
}

@Composable
private fun TranslationSheet(
    state: TranslationState,
    settings: ReaderSettings,
    onSave: SavePicture,
    close: () -> Unit
) {
    val spot = state.spot
    if (state.result != null) {
        TranslationResult(state, settings, onSave, close)
        return
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceTile)
    ) {
        TranslationHeading(
            stringResource(R.string.translate_chapter),
            spot.chapter.title,
            close
        )
        if (state.working) {
            LaunchedEffect(state) { state.start() }
            TranslationProgress(state, spot.chapter.blocks.size)
            MomijiButton(
                stringResource(R.string.plugins_cancel),
                close,
                Modifier.fillMaxWidth(),
                ButtonLook.Quiet
            )
        } else {
            TranslationOptions(state)
            Text(
                stringResource(R.string.translate_terms),
                color = MomijiTheme.colors.textSoft,
                style = MomijiTheme.text.label
            )
        }
    }
}

@Composable
private fun TranslationHeading(
    title: String,
    note: String,
    close: () -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
        Text(
            title,
            Modifier.semantics { heading() },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.heading
        )
        Text(
            note,
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.note
        )
    }
    PlainIconButton(
        R.drawable.solar_close,
        stringResource(R.string.translate_close),
        close
    )
}

@Composable
private fun TranslationProgress(state: TranslationState, total: Int) =
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        val done = state.progress
        val packs = done == 0
        val message = if (packs) {
            stringResource(R.string.translate_preparing)
        } else {
            stringResource(R.string.translate_progress, done, total)
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = Dimens.spaceMd),
            Arrangement.spacedBy(Dimens.spaceMd),
            Alignment.CenterVertically
        ) {
            Spinner(size = SpinnerSize.Page)
            Column {
                Text(message, style = MomijiTheme.text.name)
                Text(
                    state.languages,
                    style = MomijiTheme.text.note,
                    color = MomijiTheme.colors.textSoft
                )
            }
        }
        if (packs) {
            Text(
                stringResource(state.packHint),
                style = MomijiTheme.text.note,
                color = MomijiTheme.colors.textSoft
            )
        }
    }

@Composable
private fun TranslationOptions(state: TranslationState) = Column(
    Modifier.fillMaxWidth(),
    Arrangement.spacedBy(Dimens.spaceTile)
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        SettingGroup(null, Modifier.weight(1f)) {
            LanguageMenu(R.string.translate_source, state.source) {
                state.source = it
            }
        }
        SettingGroup(null, Modifier.weight(1f)) {
            LanguageMenu(R.string.translate_target, state.target) {
                state.target = it
            }
        }
    }
    SettingGroup(null) {
        SwitchSetting(
            stringResource(R.string.translate_mobile),
            state.mobile,
            { state.mobile = it }
        )
    }
    Text(
        stringResource(R.string.translate_consent),
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.note
    )
    TranslationAction(state)
}

@Composable
private fun TranslationAction(state: TranslationState) = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    if (state.failed) {
        Text(
            stringResource(R.string.translate_error),
            color = MomijiTheme.colors.error
        )
    }
    val action =
        if (state.failed) R.string.retry else R.string.translate_action
    val run = { state.working = true }
    val start = run.takeUnless { state.source == state.target }
    MomijiButton(start, Modifier.fillMaxWidth()) {
        Text(stringResource(action))
    }
}

@Composable
private fun LanguageMenu(
    title: Int,
    selected: PassageLanguage,
    pick: (PassageLanguage) -> Unit
) = MenuSetting(
    stringResource(title),
    selected.label,
    pickedBelowLabel = true
) { close ->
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

internal enum class TranslationView(val label: Int) {
    Chapter(R.string.translate_full),
    Paired(R.string.translate_pairs),
    Original(R.string.translate_original)
}

@Composable
private fun TranslationResult(
    state: TranslationState,
    settings: ReaderSettings,
    onSave: SavePicture,
    close: () -> Unit
) {
    val spot = state.spot
    val view = state.view
    val start = (spot.item - FIRST_CHAPTER_BLOCK_INDEX)
        .coerceIn(0, spot.chapter.blocks.lastIndex)
    val scroll = rememberLazyListState(start)
    val style = readingStyle(settings)
    val original = view == TranslationView.Original
    val shown = if (original) spot.chapter else state.result ?: return
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints {
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight / 2)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.spaceMd),
                Arrangement.spacedBy(Dimens.spaceTile),
                Alignment.CenterHorizontally
            ) {
                val title = spot.chapter.title
                TranslationHeading(title, state.languages, close)
                TranslationViews(state, scroll)
                if (!original) GoogleBadge()
            }
        }
        LazyColumn(Modifier.weight(1f), scroll) {
            val paired = view == TranslationView.Paired
            val pair = spot.chapter.takeIf { paired }
            val pics = ChapterPictures(onSave)
            blocks(shown, settings, style, pics, pair)
        }
    }
}

@Composable
private fun TranslationViews(
    state: TranslationState,
    scroll: LazyListState
) = FlowRow(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    for (choice in TranslationView.entries) {
        val label = stringResource(choice.label)
        PageChip(label, choice == state.view, {
            if (choice != state.view) {
                scroll.requestScrollToItem(scroll.firstVisibleItemIndex)
                state.view = choice
            }
        })
    }
}

@Composable
private fun GoogleBadge() = Image(
    painterResource(R.drawable.google_translate),
    stringResource(R.string.translate_badge),
    Modifier.background(Color.White).padding(Dimens.spaceXs)
        .shapeHeight(Dimens.spaceMd)
)
