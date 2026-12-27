package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.sonnet.plugin.SourcePicture

internal sealed interface ChapterBlock {
    data class Paragraph(val text: AnnotatedString) : ChapterBlock

    data class Heading(val text: AnnotatedString) : ChapterBlock

    data class Quote(val text: AnnotatedString) : ChapterBlock

    data object Separator : ChapterBlock

    data class Picture(
        val picture: SourcePicture,
        val alt: String = "",
        val isComic: Boolean = false
    ) : ChapterBlock
}
