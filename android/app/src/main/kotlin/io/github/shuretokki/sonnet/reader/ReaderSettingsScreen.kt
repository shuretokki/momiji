package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ChoiceSetting
import io.github.shuretokki.sonnet.design.FontSetting
import io.github.shuretokki.sonnet.design.PersistentSheet
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.StepSetting
import io.github.shuretokki.sonnet.design.Steps
import io.github.shuretokki.sonnet.design.SwitchSetting
import io.github.shuretokki.sonnet.design.sheetPeekHeight
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt

private const val TENTHS = 10
private const val PARAGRAPH_STEP = 2
private const val MARGIN_STEP = 4

/**
 * Edit reading preferences over a scrollable chapter preview.
 *
 * @param settings Preferences shown by controls and this preview.
 * @param onEdit Applies a change from a settings control.
 * @param onBack Leaves this settings screen.
 */
@Composable
internal fun ReaderSettingsScreen(
    settings: ReaderSettings,
    onEdit: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onBack: () -> Unit
) = Box(Modifier.fillMaxSize()) {
    val top = sampleTopInset
    val peek = sheetPeekHeight
    ReaderSample(settings, top, peek, onBack)
    PersistentSheet(
        stringResource(R.string.reader),
        arrayOf(
            stringResource(R.string.reading_text),
            stringResource(R.string.spacing),
            stringResource(R.string.reading_page),
            stringResource(R.string.reading_screen)
        ),
        top,
        Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Horizontal
                )
            )
    ) { tab -> SettingsGroup(tab, settings, onEdit) }
}

private typealias Edit = ((ReaderSettings) -> ReaderSettings) -> Unit

@Composable
private fun SettingsGroup(
    tab: Int,
    settings: ReaderSettings,
    onEdit: Edit
) {
    when (tab) {
        0 -> TextSettings(settings, onEdit)
        1 -> Spacing(settings, onEdit)
        2 -> PageSettings(settings, onEdit)
        else -> Behaviour(settings, onEdit)
    }
}

@Composable
private fun TextSettings(settings: ReaderSettings, onEdit: Edit) {
    FontSetting(settings.font, forInterface = false) { picked ->
        onEdit { it.copy(font = picked) }
    }
    StepSetting(
        stringResource(R.string.text_size),
        Steps(settings.textSizeSp, readerTextSizeSp)
    ) { size -> onEdit { it.copy(textSizeSp = size) } }
    ChoiceSetting(
        R.string.alignment,
        R.array.reader_alignments,
        settings.edges
    ) { picked -> onEdit { it.copy(alignment = picked) } }
    SwitchSetting(
        stringResource(R.string.bold_word_starts),
        settings.boldWordStarts,
        onChange = { on -> onEdit { it.copy(boldWordStarts = on) } }
    )
}

@Composable
private fun Spacing(settings: ReaderSettings, onEdit: Edit) {
    StepSetting(
        stringResource(R.string.line_spacing),
        tenths(settings.lineSpacing, readerLineSpacing)
    ) { gap -> onEdit { it.copy(lineSpacing = gap.fromTenths()) } }
    StepSetting(
        stringResource(R.string.paragraph_spacing),
        tenths(
            settings.paragraphSpacing,
            readerParagraphSpacing,
            PARAGRAPH_STEP
        )
    ) { gap -> onEdit { it.copy(paragraphSpacing = gap.fromTenths()) } }
    StepSetting(
        stringResource(R.string.letter_spacing),
        Steps(settings.letterSpacing, readerLetterSpacing)
    ) { gap -> onEdit { it.copy(letterSpacing = gap) } }
    StepSetting(
        stringResource(R.string.margins),
        Steps(settings.marginDp, readerMarginDp, MARGIN_STEP)
    ) { gap -> onEdit { it.copy(marginDp = gap) } }
}

private fun tenths(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Int = 1
): Steps {
    val span = range.start.toTenths()..range.endInclusive.toTenths()
    return Steps(value.toTenths(), span, step) { "${it.fromTenths()}" }
}

private fun Float.toTenths() = (this * TENTHS).roundToInt()

private fun Int.fromTenths() = toFloat() / TENTHS

@Composable
private fun PageSettings(settings: ReaderSettings, onEdit: Edit) {
    Column(Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)) {
        Text(
            stringResource(R.string.background),
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.setting
        )
        Backgrounds(settings, SonnetTheme.colors, onEdit = onEdit)
    }
    ChoiceSetting(
        R.string.reading_layout,
        R.array.reader_layouts,
        settings.layout
    ) { picked -> onEdit { it.copy(layout = picked) } }
    ChoiceSetting(
        R.string.next_chapter,
        R.array.chapter_endings,
        settings.ending
    ) { picked -> onEdit { it.copy(ending = picked) } }
    SwitchSetting(
        stringResource(R.string.place_and_time),
        settings.footer,
        onChange = { on -> onEdit { it.copy(footer = on) } }
    )
}

@Composable
private fun Behaviour(settings: ReaderSettings, onEdit: Edit) {
    SwitchSetting(
        stringResource(R.string.full_screen),
        settings.fullScreen,
        onChange = { on -> onEdit { it.copy(fullScreen = on) } }
    )
    SwitchSetting(
        stringResource(R.string.keep_screen_on),
        settings.keepScreenOn,
        onChange = { on -> onEdit { it.copy(keepScreenOn = on) } }
    )
    SwitchSetting(
        stringResource(R.string.volume_keys),
        settings.volumeKeys,
        onChange = { on -> onEdit { it.copy(volumeKeys = on) } }
    )
}
