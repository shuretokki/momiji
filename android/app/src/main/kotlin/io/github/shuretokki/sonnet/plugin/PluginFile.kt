package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** List name of plugins that a person added from a file. */
internal const val OWN_FILES = "file"

/** One plugin with its code, as a person keeps it in a file. */
@Serializable
internal data class PluginFile(
    val id: String,
    val name: String,
    val site: PluginSite,
    val lang: String,
    val version: String,
    val code: String,
    val iconUrl: String = ""
) {
    fun entry() =
        ListedPlugin(id, name, site, lang, version, url = "", iconUrl)
}

private val json = Json { ignoreUnknownKeys = true }

/**
 * Read a plugin file.
 *
 * @param text JSON object with a plugin's details and its code.
 * @return A plugin with an HTTPS site.
 * @throws IllegalArgumentException If this is not a plugin file.
 */
internal fun parsePluginFile(text: String): PluginFile {
    val file = json.decodeFromString<PluginFile>(text)
    require(file.id.isNotBlank() && file.name.isNotBlank()) {
        "Expected a plugin name"
    }
    require(file.code.isNotBlank()) { "Expected code" }
    require(isHttps(file.site.text)) { "Expected an HTTPS site" }
    require(file.iconUrl.isEmpty() || isHttps(file.iconUrl)) {
        "Expected an HTTPS icon"
    }
    return file
}
