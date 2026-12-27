package io.github.shuretokki.sonnet.design

/**
 * Set a continuous slider's bounds and its feedback steps.
 *
 * @property range Inclusive minimum and maximum slider values.
 * @property shownStep Maps a value to a step for vibration feedback.
 */
internal class SliderScale(
    val range: ClosedFloatingPointRange<Float> = 0f..1f,
    val shownStep: (Float) -> Int
)
