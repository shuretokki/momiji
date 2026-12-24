// To parse the JSON, install kotlin's serialization plugin and do:
//
// val json  = Json { allowStructuredMapKeys = true }
// val novel = json.parse(Novel.serializer(), jsonString)

package io.github.shuretokki.sonnet.shared

import kotlinx.serialization.*
import kotlinx.serialization.json.*
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.encoding.*

/**
 * A novel as every app stores and syncs it.
 */
@Serializable
data class Novel (
    val author: String? = null,
    val chapters: List<Chapter>,

    /**
     * Path inside its source.
     */
    val path: String,

    @SerialName("sourceId")
    val sourceID: String,

    val status: NovelStatus,
    val title: String
)

@Serializable
data class Chapter (
    val path: String,
    val read: Boolean,
    val title: String
)

@Serializable
enum class NovelStatus(val value: String) {
    @SerialName("ongoing") Ongoing("ongoing"),
    @SerialName("completed") Completed("completed"),
    @SerialName("paused") Paused("paused"),
    @SerialName("unknown") Unknown("unknown");
}
