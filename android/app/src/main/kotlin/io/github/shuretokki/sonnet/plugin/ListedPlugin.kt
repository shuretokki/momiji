package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Serializable
data class ListedPlugin(
    val id: String,
    val name: String,
    val site: PluginSite,
    val lang: String,
    val version: String,
    val url: String,
    val iconUrl: String
)

internal const val PLUGIN_LIMIT_BYTES = 5_000_000
private val json = Json { ignoreUnknownKeys = true }

fun parsePluginList(text: String): Result<List<ListedPlugin>> = try {
    require(text.encodeToByteArray().size <= PLUGIN_LIMIT_BYTES) {
        "Plugin list exceeds 5 MB"
    }
    val arr = json.parseToJsonElement(text)
    require(arr is JsonArray) { "Expected a plugin list array" }
    val list = arr.mapNotNull { entry ->
        val p = try {
            json.decodeFromJsonElement<ListedPlugin>(entry)
        } catch (_: IllegalArgumentException) {
            null
        }
        p?.takeIf { isHttps(it.url) && isHttps(it.iconUrl) }
    }
    Result.success(list)
} catch (e: IllegalArgumentException) {
    Result.failure(e)
}

internal fun isHttps(address: String): Boolean {
    val url = address.toHttpUrlOrNull() ?: return false
    return url.isHttps && url.username.isEmpty() &&
        url.password.isEmpty()
}
