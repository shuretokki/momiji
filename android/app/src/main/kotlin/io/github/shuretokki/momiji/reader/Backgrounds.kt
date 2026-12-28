package io.github.shuretokki.momiji.reader

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.LineSize
import io.github.shuretokki.momiji.design.MomijiColors
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.SliderScale
import io.github.shuretokki.momiji.design.ValueSlider
import io.github.shuretokki.momiji.design.pickQuiet
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.shared.Dimens
import kotlin.math.roundToInt

private val STRIP_HEIGHT = 6.dp
private const val HUE_STOPS = 7
private const val STOP_DEG = 60f
private val rainbow = Brush.horizontalGradient(
    List(HUE_STOPS) { Color.hsv(it * STOP_DEG, 1f, 1f) }
)

/**
 * Pick a page color, or mix one.
 *
 * @param settings Selected background and saved custom color.
 * @param app Theme colors to preview under App background.
 * @param onEdit Applies a change to background or mixing preferences.
 * @param modifier Layout for a swatch row and its optional mixer.
 */
@Composable
internal fun Backgrounds(
    settings: ReaderSettings,
    app: MomijiColors,
    onEdit: ((ReaderSettings) -> ReaderSettings) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val names = stringArrayResource(R.array.reader_backgrounds)
    Row(
        Modifier.fillMaxWidth().selectableGroup(),
        Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        for (choice in ReaderBackground.entries) {
            Swatch(
                settings.palette(choice, app),
                choice == settings.background,
                onClick = { onEdit { it.copy(background = choice) } },
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = names[choice.ordinal]
                },
                mixed = choice == ReaderBackground.Custom
            )
        }
    }
    AnimatedVisibility(settings.background == ReaderBackground.Custom) {
        Mixer(
            settings.custom,
            onChange = { page -> onEdit { it.copy(custom = page) } }
        )
    }
}

@Composable
private fun Swatch(
    palette: ReaderPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mixed: Boolean = false
) {
    val c = MomijiTheme.colors
    val shape = MomijiTheme.shapes.small
    val ring = if (selected) c.action else c.textSoft
    Box(
        modifier.pressFeedback()
            .pickQuiet(selected, Role.RadioButton, shape, onClick)
            .padding(vertical = Dimens.spaceXs).background(
                palette.page,
                shape
            )
            .border(
                if (selected) LineSize.thick else LineSize.thin,
                ring,
                shape
            )
            .heightIn(min = RowSize.chip),
        Alignment.Center
    ) {
        if (mixed) {
            Icon(
                painterResource(R.drawable.ph_paint_brush),
                null,
                Modifier.size(IconSize.medium),
                palette.text
            )
        } else {
            Text(
                "A",
                color = palette.text,
                style = MomijiTheme.text.name
            )
        }
    }
}

@Composable
private fun Mixer(
    page: CustomPage,
    onChange: (CustomPage) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier.padding(top = Dimens.spaceSm)) {
    val pure = page.copy(strengthPercent = 100, brightnessPercent = 100)
    Mix(
        R.string.colour,
        page.hueDeg,
        customHueDeg,
        rainbow
    ) { onChange(page.copy(hueDeg = it)) }
    Mix(
        R.string.color_strength,
        page.strengthPercent,
        customPercent,
        Brush.horizontalGradient(listOf(Color.White, pure.color))
    ) { onChange(page.copy(strengthPercent = it)) }
    Mix(
        R.string.brightness,
        page.brightnessPercent,
        customPercent,
        Brush.horizontalGradient(
            listOf(
                Color.Black,
                page.copy(brightnessPercent = 100).color
            )
        )
    ) { onChange(page.copy(brightnessPercent = it)) }
}

/**
 * Slide through one part of a color, below a strip of its results.
 *
 * @param label String resource for this color component.
 * @param value Selected amount in this component's units.
 * @param range Inclusive slider limits in those same units.
 * @param strip Gradient showing possible colors across this range.
 * @param onChange Receives a selected amount rounded to an integer.
 */
@Composable
private fun Mix(
    @StringRes label: Int,
    value: Int,
    range: IntRange,
    strip: Brush,
    onChange: (Int) -> Unit
) = Column(Modifier.padding(top = Dimens.spaceXs)) {
    Text(
        stringResource(label),
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.label
    )
    Box(
        Modifier.padding(top = Dimens.spaceXs).fillMaxWidth()
            .shapeHeight(STRIP_HEIGHT).background(
                strip,
                MomijiTheme.shapes.small
            )
    )
    ValueSlider(
        value.toFloat(),
        stringResource(label),
        { onChange(it.roundToInt()) },
        SliderScale(range.floats(), Float::roundToInt)
    )
}
