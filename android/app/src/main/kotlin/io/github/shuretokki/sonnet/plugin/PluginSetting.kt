package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** Saved choice. It holds text or a boolean. */
typealias SettingValue = JsonPrimitive

/** One setting that a plugin declares, with its first value. */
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

internal fun SettingValue.settingBoolean() =
    booleanOrNull.takeUnless { isString }

internal fun SettingValue.settingText() = content.takeIf { isString }
