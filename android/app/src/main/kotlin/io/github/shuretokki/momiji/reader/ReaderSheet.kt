package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.FontSetting
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiColors
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.SliderScale
import io.github.shuretokki.momiji.design.ValueSlider
import io.github.shuretokki.momiji.shared.Dimens
import kotlin.math.roundToInt

/**
 * Edit chapter appearance with its content still in view.
 *
 * @param settings Preferences for comic pictures or novel text.
 * @param app Theme colors for novel background choices.
 * @param isComic Whether to show comic picture settings.
 * @param callbacks Applies edits, opens full settings, or closes this
 *     sheet.
 */
@Composable
internal fun ReaderSheet(
    settings: ReaderSettings,
    app: MomijiColors,
    isComic: Boolean,
    callbacks: SheetCallbacks
) = MomijiSheet(callbacks.onDismiss, clear = true) { end ->
    val onEdit = callbacks.onEdit
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(bottom = Dimens.spaceSm)
    ) {
        val label = if (isComic) {
            ComicOptions(settings.comic, onEdit)
            R.string.all_comic_settings
        } else {
            QuickTextSettings(settings, app, onEdit)
            R.string.all_reader_settings
        }
        LinkSetting(stringResource(label), { end(callbacks.onAll) })
    }
}

@Composable
private fun QuickTextSettings(
    settings: ReaderSettings,
    app: MomijiColors,
    onEdit: ReaderEdit
) {
    TextSize(settings.textSizeSp) { size ->
        onEdit { it.copy(textSizeSp = size) }
    }
    Backgrounds(
        settings,
        app,
        onEdit,
        Modifier.padding(Dimens.spaceMd, Dimens.spaceXs)
    )
    FontSetting(settings.font, forInterface = false) { picked ->
        onEdit { it.copy(font = picked) }
    }
}

@Composable
private fun TextSize(size: Int, onChange: (Int) -> Unit) = Row(
    Modifier.padding(horizontal = Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceTile),
    Alignment.CenterVertically
) {
    SizeMark(MomijiTheme.text.label)
    ValueSlider(
        size.toFloat(),
        stringResource(R.string.text_size),
        { onChange(it.roundToInt()) },
        SliderScale(readerTextSizeSp.floats(), Float::roundToInt),
        Modifier.weight(1f)
    )
    SizeMark(MomijiTheme.text.title)
}

@Composable
private fun SizeMark(style: TextStyle) = Text(
    "Aa",
    Modifier.clearAndSetSemantics { },
    color = MomijiTheme.colors.text,
    style = style
)

/**
 * Use integer limits as endpoints for a continuous slider.
 *
 * @return Inclusive floating-point interval with converted endpoints,
 *     empty if its converted start exceeds its end.
 */
internal fun IntRange.floats() = first.toFloat()..last.toFloat()
