package io.github.shuretokki.sonnet.design

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * Adjust a continuous value and request vibration at step changes.
 *
 * External value changes update this slider outside a drag.
 *
 * @param value Setting value within this slider's range.
 * @param label Name of this slider for a screen reader.
 * @param onChange Receives a new value, or null to dim and disable.
 * @param scale Allowed range and mapping to visible steps.
 * @param modifier Layout for this slider.
 */
@Composable
internal fun ValueSlider(
    value: Float,
    label: String,
    onChange: ((Float) -> Unit)?,
    scale: SliderScale,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colors = SliderDefaults.colors()
    val slider = rememberSliderState(value, 0, scale.range)
    SideEffect(value) {
        if (!slider.isDragging) slider.value = value
    }
    Slider(
        slider,
        {
            if (onChange == null) return@Slider
            if (scale.shownStep(slider.value) != scale.shownStep(it)) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentFrequentTick
                )
            }
            slider.value = it
            onChange(it)
        },
        modifier.dimUnless(onChange != null)
            .semantics { contentDescription = label },
        enabled = onChange != null,
        colors = colors.copy(
            disabledThumbColor = colors.thumbColor,
            disabledActiveTrackColor = colors.activeTrackColor,
            disabledInactiveTrackColor = colors.inactiveTrackColor,
            disabledActiveTickColor = colors.activeTickColor,
            disabledInactiveTickColor = colors.inactiveTickColor
        )
    )
}
