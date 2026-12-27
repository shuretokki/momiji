package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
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
 * Picture that a plugin names.
 *
 * @property address Web address or inline picture.
 * @property key Source that this picture belongs to.
 * @property spare Address to load when [address] fails.
 */
internal data class SourcePicture(
    val address: String,
    val key: SourceKey,
    val spare: String? = null
) {
    /** Ask for a full-size picture, and keep this one as a spare. */
    fun original(): SourcePicture {
        val full = address.replace(sizeSuffix, "")
        return if (full == address) {
            this
        } else {
            SourcePicture(
                full,
                key,
                spare = address
            )
        }
    }

    fun cacheKey(): String = with(key) {
        "source-picture:${listUrl.length}:$listUrl" +
            "${id.length}:$id$address"
    }
}

internal fun String?.picture(key: SourceKey?): SourcePicture? =
    key?.takeUnless { isNullOrBlank() }
        ?.let { SourcePicture(orEmpty(), it) }

@Serializable
data class NovelLink(
    val name: String,
    val path: NovelPath,
    val cover: String? = null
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
