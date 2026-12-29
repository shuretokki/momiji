package io.github.shuretokki.momiji.design

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens
import kotlin.enums.enumEntries

private val TRACK_INSET = 8.dp
private val NUMBER_WIDTH = 36.dp
private val TRACK_RADIUS = 10.dp
private val PILL_SHAPE = RoundedCornerShape(8.dp)
private val pillInset = PaddingValues(vertical = TRACK_INSET + 2.dp)

/**
 * Pick one of a few short choices beside a setting name.
 *
 * @param label String resource for this setting's name.
 * @param names String array resource with one name per enum value, in
 *     enum order.
 * @param selected Choice currently shown as active.
 * @param onSelect Receives a choice when pressed, even if active.
 */
@Composable
internal inline fun <reified T : Enum<T>> ChoiceSetting(
    @StringRes label: Int,
    @ArrayRes names: Int,
    selected: T,
    crossinline onSelect: (T) -> Unit
) {
    val labels = stringArrayResource(names)
    SettingRow(stringResource(label)) {
        Track(Modifier.selectableGroup()) {
            for (choice in enumEntries<T>()) {
                Segment(labels[choice.ordinal], choice == selected) {
                    onSelect(choice)
                }
            }
        }
    }
}

/**
 * Draw a low track for controls that take touches at full row height.
 *
 * @param modifier Layout and semantics for this track.
 * @param content Controls arranged side by side within this track.
 */
@Composable
internal fun Track(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val fill = MomijiTheme.colors.raised
    Row(
        modifier.heightIn(min = SETTING_HEIGHT)
            .height(IntrinsicSize.Min).drawBehind {
                val inset = TRACK_INSET.toPx()
                drawRoundRect(
                    fill,
                    Offset(0f, inset),
                    Size(size.width, size.height - inset * 2),
                    CornerRadius(TRACK_RADIUS.toPx())
                )
            }.padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Show one radio choice in a shared track.
 *
 * @param label Short visible name that fits on one line.
 * @param selected Whether this choice is active.
 * @param onClick Action for every press. Only an inactive choice
 *     requests vibration.
 */
@Composable
internal fun Segment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val c = MomijiTheme.colors
    val fill =
        if (selected) Modifier.background(c.hero) else Modifier
    Box(
        Modifier.fillMaxHeight().focusRing(PILL_SHAPE).selectable(
            selected,
            interactionSource = null,
            indication = null,
            role = Role.RadioButton
        ) {
            if (!selected) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentTick
                )
            }
            onClick()
        }.padding(pillInset).clip(PILL_SHAPE)
            .then(fill).padding(horizontal = Dimens.spaceTile),
        Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) c.onHero else c.textSoft,
            fontWeight = if (selected) FontWeight.SemiBold else null,
            maxLines = 1,
            style = MomijiTheme.text.label
        )
    }
}

/**
 * Change a number with a minus and a plus button.
 *
 * Each button is disabled if its next value falls outside its range.
 *
 * @param label Visible setting name used in accessible action labels.
 * @param steps Value, allowed range, step size, and display text.
 * @param onChange Receives an allowed value after a press.
 */
@Composable
internal fun StepSetting(
    label: String,
    steps: Steps,
    onChange: (Int) -> Unit
) = SettingRow(label) {
    Track {
        StepButton(label, steps, -1, onChange)
        Text(
            steps.shown(steps.value),
            Modifier.widthIn(min = NUMBER_WIDTH),
            color = MomijiTheme.colors.text,
            maxLines = 1,
            textAlign = TextAlign.Center,
            style = MomijiTheme.text.label
        )
        StepButton(label, steps, 1, onChange)
    }
}

/**
 * Whole number that moves in steps.
 *
 * @property value Current whole number.
 * @property range Inclusive bounds for proposed values.
 * @property size Amount added or removed per press.
 * @property shown Text for a number.
 */
internal class Steps(
    val value: Int,
    val range: IntRange,
    val size: Int = 1,
    val shown: (Int) -> String = Int::toString
)

@Composable
private fun StepButton(
    label: String,
    steps: Steps,
    sign: Int,
    onChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val next = steps.value + sign * steps.size
    val on = next in steps.range
    val (icon, name) = if (sign < 0) {
        R.drawable.solar_minus to R.string.less_of
    } else {
        R.drawable.solar_add to R.string.more_of
    }
    val tint = MomijiTheme.colors.text
    Box(
        Modifier.fillMaxHeight().widthIn(min = RowSize.touch)
            .pressArea(PILL_SHAPE, pillInset, on) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentFrequentTick
                )
                onChange(next)
            }.padding(horizontal = Dimens.spaceTile),
        Alignment.Center
    ) {
        Icon(
            painterResource(icon),
            stringResource(name, label),
            Modifier.size(IconSize.small),
            if (on) tint else tint.copy(alpha = Fade.OFF)
        )
    }
}
