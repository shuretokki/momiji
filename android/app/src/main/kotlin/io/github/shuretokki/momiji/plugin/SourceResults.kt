package io.github.shuretokki.momiji.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json

internal val sourceResultJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

// wordpress keeps an original beside each "name-193x278.jpg".
private val sizeSuffix = Regex(
    """-\d{2,4}x\d{2,4}(?=\.(?:jpe?g|png|webp|avif)(?:\?|$))""",
    RegexOption.IGNORE_CASE
)

/**
 * Link a picture to its source and optional fallback address.
 *
 * @property address Web address or inline image data URL.
 * @property key Source that this picture belongs to.
 * @property spare Address to load when [address] fails, or null.
 * @property loadingColor Opaque ARGB fill, or null for default fill.
 */
internal data class SourcePicture(
    val address: String,
    val key: SourceKey,
    val spare: String? = null,
    val loadingColor: Int? = null
) {
    /**
     * Ask for a full-size picture, and keep this one as a spare.
     *
     * @return Picture with a full-size address and fallback, or this
     *     picture if its address has no recognized size suffix.
     */
    fun original(): SourcePicture {
        val full = address.replace(sizeSuffix, "")
        return if (full == address) {
            this
        } else {
            copy(address = full, spare = address)
        }
    }

    /**
     * Keep cached pictures from different sources separate.
     *
     * @return Cache key for this source and primary picture address.
     */
    fun cacheKey(): String = with(key) {
        "source-picture:${listUrl.length}:$listUrl" +
            "${id.length}:$id$address"
    }
}

/**
 * Link a cover address to a plugin for that plugin's image requests.
 *
 * @param key Source that owns this address, or null if unknown.
 * @return Source picture, or null if its address is blank or absent
 *     or its source is unknown.
 */
internal fun String?.picture(key: SourceKey?): SourcePicture? {
    if (key == null || isNullOrBlank()) return null
    return SourcePicture(this, key)
}

@Serializable
data class NovelLink(
    val name: String,
    val path: NovelPath,
    val cover: String? = null,
    val kind: TitleKind? = null,
    @Transient internal val defaultKind: TitleKind? = null
) {
    val hasCover get() = !cover.isNullOrBlank()
}

@Serializable
data class SourceNovel(
    val name: String,
    val path: NovelPath,
    val cover: String? = null,
    val author: String? = null,
    val artist: String? = null,
    val status: String? = null,
    val summary: String? = null,
    val genres: String? = null,
    val chapters: List<ChapterLink> = emptyList(),
    val totalPages: Int? = null,
    val rating: Double? = null,
    val kind: TitleKind? = null
)

@Serializable
data class ChapterLink(
    val name: String,
    val path: ChapterPath,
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
