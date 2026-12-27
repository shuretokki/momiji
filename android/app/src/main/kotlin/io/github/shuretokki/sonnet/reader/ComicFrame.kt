package io.github.shuretokki.sonnet.reader

internal data class ComicFrame(
    val block: ChapterBlock.Picture,
    val pictureSize: ComicSize?,
    val page: ComicPage?,
    val zoom: ComicZoom
)
