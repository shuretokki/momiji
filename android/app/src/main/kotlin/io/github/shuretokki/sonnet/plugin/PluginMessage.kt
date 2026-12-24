package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
sealed interface PluginMessage {
    @Serializable
    @SerialName("fetch")
    data class Fetch(
        val id: Int,
        val url: String,
        val method: String,
        val headers: Map<String, String>,
        val body: String?
    ) : PluginMessage

    @Serializable
    @SerialName("sleep")
    data class Sleep(val id: Int, val ms: Long) : PluginMessage

    @Serializable
    @SerialName("done")
    data class Done(val value: JsonElement) : PluginMessage

    @Serializable
    @SerialName("error")
    data class Failure(val message: String) : PluginMessage
}

@Serializable
sealed interface PluginCall {
    @Serializable
    @SerialName("searchNovels")
    data class Search(val term: String, val page: Int) : PluginCall

    @Serializable
    @SerialName("parseNovel")
    data class Novel(val path: String) : PluginCall

    @Serializable
    @SerialName("parseChapter")
    data class Chapter(val path: String) : PluginCall
}

@Serializable
data class Page(
    val status: Int,
    val url: String,
    val headers: Map<String, String>,
    val body: String
)

@Serializable
data class PageError(val error: String)

class PluginException(message: String) : Exception(message)
