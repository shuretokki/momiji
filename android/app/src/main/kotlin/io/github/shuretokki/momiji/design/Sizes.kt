package io.github.shuretokki.momiji.design

import androidx.compose.ui.unit.dp

/** Icon sizes. Small sits in text, medium in rows, large alone. */
internal object IconSize {
    val small = 16.dp
    val medium = 20.dp
    val large = 24.dp
}

/** Lowest height of a row. Tall fits a name with a note below it. */
internal object RowSize {
    val chip = 36.dp
    val touch = 48.dp

    /** Space above and below a chip that still takes touches. */
    val chipInset = (touch - chip) / 2
    val plain = 56.dp
    val tall = 64.dp
}

/** Cover widths, from a list line up to a tile. */
internal object CoverSize {
    val line = 48.dp
    val card = 76.dp
    val sheet = 92.dp
    val tile = 104.dp
}

/** Plugin icon widths: inside a line, in a list row, on its page. */
internal object PluginSize {
    val line = 28.dp
    val row = 40.dp
    val page = 56.dp
}

/** Strip for buttons, those buttons, and space above a section. */
internal object PageSize {
    val strip = 52.dp
    val button = 46.dp
    val section = 28.dp

    /** Above a shelf, whose heading is as tall as a touch target. */
    val shelf = 16.dp
}

internal object LineSize {
    val thin = 1.dp
    val thick = 2.dp
}

/** How much of a color shows. */
internal object Fade {
    /** Dividers and shapes that wait for content. */
    const val FAINT = 0.08f

    /** Fill behind something in that same color. */
    const val TINT = 0.16f

    /** Controls that cannot be used now. */
    const val OFF = 0.4f
}
