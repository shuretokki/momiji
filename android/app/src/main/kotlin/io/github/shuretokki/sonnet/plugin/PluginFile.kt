package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Group plugins installed from files under a shared list key. */
internal const val OWN_FILES = "file"

/**
 * Carry one local plugin's source code and installation metadata.
 *
 * @property id Nonblank identifier for this local plugin.
 * @property name Nonblank name to show after installation.
 * @property site HTTPS address of this plugin's site.
 * @property lang Language label to show with this plugin.
 * @property version Version label to record with this code.
 * @property code Nonblank JavaScript source to install.
 * @property iconUrl HTTPS icon address, or empty to omit an image.
 */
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
    /**
     * Prepare metadata for installing locally supplied code.
     *
     * @return Plugin entry with an empty download address.
     */
    fun entry() =
        ListedPlugin(id, name, site, lang, version, url = "", iconUrl)
}

private val json = Json { ignoreUnknownKeys = true }

/**
 * Validate plugin metadata and code from a local file.
 *
 * @param text JSON object with a plugin's details and its code.
 * @return Plugin with an HTTPS site and an HTTPS or empty icon address.
 * @throws IllegalArgumentException If required fields are invalid.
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
