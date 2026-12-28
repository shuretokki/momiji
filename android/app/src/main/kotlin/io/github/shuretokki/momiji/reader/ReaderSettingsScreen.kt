package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ChoiceSetting
import io.github.shuretokki.momiji.design.FontSetting
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.StepSetting
import io.github.shuretokki.momiji.design.Steps
import io.github.shuretokki.momiji.design.SwitchSetting
import io.github.shuretokki.momiji.shared.Dimens
import kotlin.math.roundToInt

private const val TENTHS = 10
private const val PARAGRAPH_STEP = 2
private const val MARGIN_STEP = 4

/**
 * Edit novel preferences over a scrollable text preview.
 *
 * @param settings Preferences shown by controls and this preview.
 * @param onEdit Applies a change from a settings control.
 * @param onBack Leaves this settings screen.
 */
@Composable
internal fun ReaderSettingsScreen(
    settings: ReaderSettings,
    onEdit: ReaderEdit,
    onBack: () -> Unit
) = ReaderSettingsFrame(
    title = stringResource(R.string.reader),
    tabs = arrayOf(
        stringResource(R.string.reading_text),
        stringResource(R.string.spacing),
        stringResource(R.string.reading_page),
        stringResource(R.string.reading_screen)
    ),
    sample = { ReaderSample(settings, it, onBack) }
) { tab ->
    SettingsGroup(tab, settings, onEdit)
}

internal typealias ReaderEdit =
    ((ReaderSettings) -> ReaderSettings) -> Unit

@Composable
private fun SettingsGroup(
    tab: Int,
    settings: ReaderSettings,
    onEdit: ReaderEdit
) {
    when (tab) {
        0 -> TextSettings(settings, onEdit)
        1 -> Spacing(settings, onEdit)
        2 -> PageSettings(settings, onEdit)
        else -> ScreenSettings(settings, onEdit)
    }
}

@Composable
private fun TextSettings(settings: ReaderSettings, onEdit: ReaderEdit) {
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
private fun Spacing(settings: ReaderSettings, onEdit: ReaderEdit) {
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
private fun PageSettings(settings: ReaderSettings, onEdit: ReaderEdit) {
    Column(Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)) {
        Text(
            stringResource(R.string.background),
            color = MomijiTheme.colors.text,
            style = MomijiTheme.text.setting
        )
        Backgrounds(settings, MomijiTheme.colors, onEdit = onEdit)
    }
    ChoiceSetting(
        R.string.reading_layout,
        R.array.reader_layouts,
        settings.layout
    ) { picked -> onEdit { it.copy(layout = picked) } }
    EndingSetting(settings, onEdit)
    SwitchSetting(
        stringResource(R.string.place_and_time),
        settings.footer,
        onChange = { on -> onEdit { it.copy(footer = on) } }
    )
}
