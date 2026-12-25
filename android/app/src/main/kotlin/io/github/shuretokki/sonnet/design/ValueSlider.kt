package io.github.shuretokki.sonnet.design

import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
internal fun ValueSlider(
    value: Float,
    label: String,
    onChange: (Float) -> Unit,
    scale: SliderScale,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val slider = rememberSliderState(value, 0, scale.range)
    LaunchedEffect(value) {
        if (!slider.isDragging) slider.value = value
    }
    Slider(
        slider,
        {
            if (scale.shownStep(slider.value) != scale.shownStep(it)) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentFrequentTick
                )
            }
            slider.value = it
            onChange(it)
        },
        modifier.semantics { contentDescription = label }
    )
}
