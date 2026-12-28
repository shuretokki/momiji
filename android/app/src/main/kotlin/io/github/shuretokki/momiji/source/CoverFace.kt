package io.github.shuretokki.momiji.source

/** Set what a cover shows besides its picture. */
internal enum class CoverFace {
    /** Title while no picture shows, for covers in a card or a row. */
    Plain,

    /** Title, plus an edge that catches light in styles with edges. */
    Glass,

    /** Color alone, for places that write a title over their cover. */
    Wordless
}
