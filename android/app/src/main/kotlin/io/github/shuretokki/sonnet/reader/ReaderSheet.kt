package io.github.shuretokki.sonnet.reader

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.FontChoices
import io.github.shuretokki.sonnet.design.Segment
import io.github.shuretokki.sonnet.design.SegmentedChoice
import io.github.shuretokki.sonnet.design.SliderScale
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.SwitchRow
import io.github.shuretokki.sonnet.design.ValueSlider
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt

private const val TENTHS = 10f

private typealias Edit = ((ReaderSettings) -> ReaderSettings) -> Unit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSheet(
    settings: ReaderSettings,
    app: SonnetColors,
    onEdit: Edit,
    onDismiss: () -> Unit
) = ModalBottomSheet(onDismiss, scrimColor = Color.Transparent) {
    var display by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceMd)
            .padding(bottom = Dimens.spaceLg),
        Arrangement.spacedBy(Dimens.spaceMd)
    ) {
        SegmentedChoice(stringResource(R.string.reading_settings)) {
            Segment(
                stringResource(R.string.reading_text),
                !display,
                { display = false },
                Modifier.weight(1f)
            )
            Segment(
                stringResource(R.string.reading_display),
                display,
                { display = true },
                Modifier.weight(1f)
            )
        }
        if (display) {
            DisplaySettings(settings, onEdit)
        } else {
            Backgrounds(settings, app, onEdit)
            TextShape(settings, onEdit)
            TextSpace(settings, onEdit)
        }
    }
}

@Composable
private fun DisplaySettings(settings: ReaderSettings, onEdit: Edit) =
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd)) {
        Choice(
            R.string.reading_layout,
            R.array.reader_layouts,
            settings.layout.ordinal
        ) { i -> onEdit { it.copy(layout = ReaderLayout.entries[i]) } }
        Choice(
            R.string.next_chapter,
            R.array.chapter_endings,
            settings.ending.ordinal
        ) { i -> onEdit { it.copy(ending = ChapterEnding.entries[i]) } }
        SwitchRow(
            stringResource(R.string.full_screen),
            settings.fullScreen
        ) { on -> onEdit { it.copy(fullScreen = on) } }
        SwitchRow(
            stringResource(R.string.bold_word_starts),
            settings.boldWordStarts
        ) { on -> onEdit { it.copy(boldWordStarts = on) } }
    }

@Composable
private fun Backgrounds(
    settings: ReaderSettings,
    app: SonnetColors,
    onEdit: Edit
) = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    val names = stringArrayResource(R.array.reader_backgrounds)
    val picked = settings.background
    LabelRow(
        stringResource(R.string.background),
        names[picked.ordinal]
    )
    Row(
        Modifier.fillMaxWidth().selectableGroup(),
        Arrangement.SpaceBetween
    ) {
        for (choice in ReaderBackground.entries) {
            val name = names[choice.ordinal]
            Swatch(choice.palette(app), name, choice == picked) {
                onEdit { it.copy(background = choice) }
            }
        }
    }
}

@Composable
private fun Swatch(
    palette: ReaderPalette,
    name: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = SonnetTheme.colors
    val ring = if (selected) colors.text else colors.textSoft
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(palette.page)
            .border(if (selected) 3.dp else 1.dp, ring, CircleShape)
            .selectable(
                selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics { contentDescription = name },
        Alignment.Center
    ) {
        Text(
            "A",
            color = palette.text,
            style = SonnetTheme.text.heading
        )
    }
}

@Composable
private fun TextShape(settings: ReaderSettings, onEdit: Edit) = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd)
) {
    FontChoices(settings.font, forInterface = false) { font ->
        onEdit { it.copy(font = font) }
    }
    Choice(
        R.string.alignment,
        R.array.reader_alignments,
        settings.edges.ordinal
    ) { i ->
        onEdit { it.copy(alignment = ReaderAlignment.entries[i]) }
    }
}

@Composable
private fun Choice(
    @StringRes title: Int,
    @ArrayRes names: Int,
    selected: Int,
    onPick: (Int) -> Unit
) = SegmentedChoice(stringResource(title)) {
    for ((i, name) in stringArrayResource(names).withIndex()) {
        Segment(name, i == selected, { onPick(i) }, Modifier.weight(1f))
    }
}

@Composable
private fun TextSpace(settings: ReaderSettings, onEdit: Edit) = Column {
    val size = settings.textSizeSp
    val sizeLabel = stringResource(R.string.text_size)
    LabelRow(sizeLabel, "$size")
    ValueSlider(
        size.toFloat(),
        sizeLabel,
        { onEdit { old -> old.copy(textSizeSp = it.roundToInt()) } },
        SliderScale(readerTextSizeSp.floats(), Float::roundToInt)
    )
    val spacing = settings.lineSpacing
    val spacingLabel = stringResource(R.string.line_spacing)
    LabelRow(
        spacingLabel,
        "${(spacing * TENTHS).roundToInt() / TENTHS}"
    )
    ValueSlider(
        spacing,
        spacingLabel,
        { onEdit { old -> old.copy(lineSpacing = it) } },
        SliderScale(readerLineSpacing) { (it * TENTHS).roundToInt() }
    )
    val margin = settings.marginDp
    val marginLabel = stringResource(R.string.margins)
    LabelRow(marginLabel, "$margin")
    ValueSlider(
        margin.toFloat(),
        marginLabel,
        { onEdit { old -> old.copy(marginDp = it.roundToInt()) } },
        SliderScale(readerMarginDp.floats(), Float::roundToInt)
    )
}

private fun IntRange.floats() = first.toFloat()..last.toFloat()

@Composable
private fun LabelRow(label: String, value: String) = Row {
    Text(
        label,
        Modifier.weight(1f),
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.body
    )
    Text(
        value,
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.body
    )
}
