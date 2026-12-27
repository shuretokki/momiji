package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.sonnet.plugin.SourcePicture

/** Represent one text or picture item in a chapter's reading order. */
internal sealed interface ChapterBlock {
    data class Paragraph(val text: AnnotatedString) : ChapterBlock

    data class Heading(val text: AnnotatedString) : ChapterBlock

    data class Quote(val text: AnnotatedString) : ChapterBlock

    data object Separator : ChapterBlock

    /**
     * Represent an image from an illustrated chapter or comic strip.
     *
     * @property picture Image address and its source identity.
     * @property alt Text for accessibility, empty if none is supplied.
     * @property isComic Whether this image uses comic page loading.
     */
    data class Picture(
        val picture: SourcePicture,
        val alt: String = "",
        val isComic: Boolean = false
    ) : ChapterBlock
}
