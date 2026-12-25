package io.github.shuretokki.sonnet.design

/**
 * Second action behind a long press.
 *
 * @property label What a screen reader says for it.
 */
internal class Hold(val label: String, val action: () -> Unit)
