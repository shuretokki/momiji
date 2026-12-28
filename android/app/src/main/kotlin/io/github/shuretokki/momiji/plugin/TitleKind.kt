package io.github.shuretokki.momiji.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Classify a title for a reader before loading its chapters. */
@Serializable
enum class TitleKind {
    @SerialName("novel")
    Novel,

    @SerialName("comic")
    Comic
}
