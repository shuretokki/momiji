package io.github.shuretokki.sonnet.design

/**
 * Describe values a slider covers.
 *
 * @param range Smallest and largest value.
 * @param shownStep Convert a value to a step that a person sees change.
 */
internal class SliderScale(
    val range: ClosedFloatingPointRange<Float> = 0f..1f,
    val shownStep: (Float) -> Int
)
