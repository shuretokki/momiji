package io.github.shuretokki.sonnet.reader.comic

import io.github.shuretokki.sonnet.reader.ChapterBlock

internal data class ComicFrame(
    val block: ChapterBlock.Picture,
    val pictureSize: ComicSize?,
    val page: ComicPage?,
    val zoom: ComicZoom
)
