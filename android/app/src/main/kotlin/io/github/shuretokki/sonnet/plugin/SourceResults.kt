package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal val sourceResultJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

internal data class SourcePicture(
    val address: String,
    val key: SourceKey
) {
    fun cacheKey(): String = with(key) {
        "source-picture:${listUrl.length}:$listUrl" +
            "${id.length}:$id$address"
    }
}

internal fun String?.picture(key: SourceKey?): SourcePicture? =
    if (this != null && key != null) SourcePicture(this, key) else null

@Serializable
data class NovelLink(
    val name: String,
    val path: String,
    val cover: String? = null
)

@Serializable
data class SourceNovel(
    val name: String,
    val path: String,
    val cover: String? = null,
    val author: String? = null,
    val artist: String? = null,
    val status: String? = null,
    val summary: String? = null,
    val genres: String? = null,
    val chapters: List<ChapterLink> = emptyList(),
    val totalPages: Int? = null,
    val rating: Double? = null
)

@Serializable
data class ChapterLink(
    val name: String,
    val path: String,
    val releaseTime: String? = null,
    val chapterNumber: Double? = null,
    val page: String? = null
)

@Serializable
internal data class ChapterPage(val chapters: List<ChapterLink>)

@Serializable
sealed interface ChapterContent {
    @Serializable
    @SerialName("text")
    data class Text(val html: String) : ChapterContent

    @Serializable
    @SerialName("pictures")
    data class Pictures(val urls: List<String>) : ChapterContent
}
