package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.FontSetting
import io.github.shuretokki.sonnet.design.LinkSetting
import io.github.shuretokki.sonnet.design.SliderScale
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.ValueSlider
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt

/** Change what readers change most, with a chapter still in view. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSheet(
    settings: ReaderSettings,
    app: SonnetColors,
    callbacks: SheetCallbacks
) = ModalBottomSheet(
    callbacks.onDismiss,
    scrimColor = Color.Transparent
) {
    val onEdit = callbacks.onEdit
    Column(Modifier.padding(bottom = Dimens.spaceSm)) {
        TextSize(settings.textSizeSp) { size ->
            onEdit { it.copy(textSizeSp = size) }
        }
        Backgrounds(
            settings.background,
            app,
            48.dp,
            Modifier.fillMaxWidth().padding(14.dp, Dimens.spaceXs)
        ) { picked -> onEdit { it.copy(background = picked) } }
        FontSetting(settings.font, forInterface = false) { picked ->
            onEdit { it.copy(font = picked) }
        }
        LinkSetting(
            stringResource(R.string.all_reader_settings),
            callbacks.onAll
        )
    }
}

@Composable
private fun TextSize(size: Int, onChange: (Int) -> Unit) = Row(
    Modifier.padding(horizontal = 18.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically
) {
    SizeMark(SonnetTheme.text.label)
    ValueSlider(
        size.toFloat(),
        stringResource(R.string.text_size),
        { onChange(it.roundToInt()) },
        SliderScale(readerTextSizeSp.floats(), Float::roundToInt),
        Modifier.weight(1f)
    )
    SizeMark(SonnetTheme.text.title)
}

@Composable
private fun SizeMark(style: TextStyle) = Text(
    "Aa",
    Modifier.clearAndSetSemantics { },
    color = SonnetTheme.colors.text,
    style = style
)

private fun IntRange.floats() = first.toFloat()..last.toFloat()
