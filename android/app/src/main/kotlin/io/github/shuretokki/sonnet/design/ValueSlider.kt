package io.github.shuretokki.sonnet.design

import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
internal fun ValueSlider(
    value: Float,
    label: String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val slider = rememberSliderState(value, 0, range)
    LaunchedEffect(value) {
        if (!slider.isDragging) slider.value = value
    }
    Slider(
        slider,
        {
            slider.value = it
            onChange(it)
        },
        modifier.semantics { contentDescription = label }
    )
}
