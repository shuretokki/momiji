package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TitleKind {
    @SerialName("novel")
    Novel,

    @SerialName("comic")
    Comic
}
