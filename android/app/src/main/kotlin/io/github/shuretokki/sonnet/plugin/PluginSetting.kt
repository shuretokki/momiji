package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** Store a person's choice as text or a boolean. */
typealias SettingValue = JsonPrimitive

/** Describe a plugin setting together with its default value. */
@Serializable
sealed interface PluginSetting {
    val label: String

    @Serializable
    @SerialName("Switch")
    data class Switch(override val label: String, val value: Boolean) :
        PluginSetting

    @Serializable
    @SerialName("Select")
    data class Select(
        override val label: String,
        val value: String,
        val options: List<FilterOption>
    ) : PluginSetting

    @Serializable
    @SerialName("Text")
    data class Text(override val label: String, val value: String) :
        PluginSetting
}

/**
 * Read a saved switch choice without coercing quoted text.
 *
 * @return Boolean choice, or null for any other value.
 */
internal fun SettingValue.settingBoolean() =
    booleanOrNull.takeUnless { isString }

/**
 * Read a saved text or menu choice without coercing other values.
 *
 * @return Stored text, including empty text, or null for other values.
 */
internal fun SettingValue.settingText() = content.takeIf { isString }
