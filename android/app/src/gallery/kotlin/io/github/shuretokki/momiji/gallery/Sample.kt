package io.github.shuretokki.momiji.gallery

import androidx.compose.runtime.Composable

/**
 * One design part on show.
 *
 * @property name Name of this part in code.
 * @property note When to use it, in one or two short sentences.
 * @property content This part in each state worth seeing.
 */
internal class Sample(
    val name: String,
    val note: String,
    val content: @Composable () -> Unit
)

internal class Chapter(val title: String, val samples: List<Sample>)
