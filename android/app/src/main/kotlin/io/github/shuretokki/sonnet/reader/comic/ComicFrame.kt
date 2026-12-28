package io.github.shuretokki.sonnet.reader.comic

import io.github.shuretokki.sonnet.reader.ChapterBlock

/**
 * Supply what a comic picture needs to reserve space and draw pixels.
 *
 * @property block Picture source and optional accessibility text.
 * @property pictureSize Source dimensions, or null before measurement.
 * @property page Load attempt at this position, or null before a load
 *     completes or outside its active window.
 * @property zoom Scale and horizontal offset for drawing this strip.
 * @property shadeOpacity Opacity of black shading, from 0 to 1.
 */
internal data class ComicFrame(
    val block: ChapterBlock.Picture,
    val pictureSize: ComicSize?,
    val page: ComicPage?,
    val zoom: ComicZoom,
    val shadeOpacity: Float
)
