package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

@Serializable
sealed interface SourceFilter {
    val label: String

    @Serializable
    @SerialName("Text")
    data class Text(override val label: String, val value: String) :
        SourceFilter

    @Serializable
    @SerialName("Picker")
    data class Picker(
        override val label: String,
        val value: String,
        val options: List<FilterOption>
    ) : SourceFilter

    @Serializable
    @SerialName("Checkbox")
    data class Checkbox(
        override val label: String,
        val value: List<String>,
        val options: List<FilterOption>
    ) : SourceFilter

    @Serializable
    @SerialName("Switch")
    data class Switch(override val label: String, val value: Boolean) :
        SourceFilter

    @Serializable
    @SerialName("XCheckbox")
    data class XCheckbox(
        override val label: String,
        val value: CheckboxSelection,
        val options: List<FilterOption>
    ) : SourceFilter

    @Serializable
    @SerialName("MultiText")
    data class MultiText(
        override val label: String,
        val value: List<String>
    ) : SourceFilter
}

@Serializable
data class FilterOption(val label: String, val value: String)

@Serializable
data class CheckboxSelection(
    val include: List<String> = emptyList(),
    val exclude: List<String> = emptyList()
)

/**
 * Read filter defaults while skipping unsupported or invalid entries.
 *
 * @param json Object containing filter definitions by key.
 * @return Usable filters by key, or an empty map when none are usable.
 */
internal fun decodeSourceFilters(
    json: JsonElement
): Map<String, SourceFilter> = buildMap {
    val defs =
        sourceResultJson.decodeFromJsonElement<JsonObject>(json)
    for ((key, entry) in defs) {
        val def = decodeSourceFilter(entry) ?: continue
        val _ = put(key, def)
    }
}

private fun decodeSourceFilter(entry: JsonElement): SourceFilter? {
    val type = (entry as? JsonObject)?.get("type") as? JsonPrimitive
    val codec = filterSerializers[type?.content] ?: return null
    return try {
        sourceResultJson.decodeFromJsonElement(codec, entry)
    } catch (_: SerializationException) {
        null
    }
}

private val filterSerializers = listOf(
    SourceFilter.Text.serializer(),
    SourceFilter.Picker.serializer(),
    SourceFilter.Checkbox.serializer(),
    SourceFilter.Switch.serializer(),
    SourceFilter.XCheckbox.serializer(),
    SourceFilter.MultiText.serializer()
).associateBy { it.descriptor.serialName }

/**
 * Pack filter choices for a browse call without their display labels.
 *
 * @param filters Chosen filters by source key, empty to send none.
 * @return Object with each filter's type and value, keyed as supplied.
 */
internal fun encodeFilterValues(
    filters: Map<String, SourceFilter>
): JsonObject = JsonObject(
    filters.mapValues { (_, def) ->
        val obj = sourceResultJson.encodeToJsonElement(def)
        JsonObject(
            obj.jsonObject.filterKeys {
                it == "type" || it == "value"
            }
        )
    }
)
