package io.github.shuretokki.momiji.reader.comic

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.IntRect
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Style
import io.github.shuretokki.momiji.design.momijiColors
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.reader.ChapterBlock
import io.github.shuretokki.momiji.reader.ReadyChapter
import io.github.shuretokki.momiji.reader.Strip
import io.github.shuretokki.momiji.reader.contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComicEndingTest {
    private val picture = SourcePicture(
        "https://example.org/picture.png",
        SourceKey("https://example.org/list", "comic")
    )

    @Test
    fun bottomEdgeBounds_takeThinStripFromBottom() {
        val rect = ComicSize(800, 1000).bottomEdgeBounds()
        assertEquals(IntRect(0, 980, 800, 1000), rect)
        assertEquals(4, rect.edgeSampleSize())
    }

    @Test
    fun bottomEdgeBounds_keepAtLeastOneRow() {
        val rect = ComicSize(2, 2).bottomEdgeBounds()
        assertEquals(IntRect(0, 1, 2, 2), rect)
        assertEquals(1, rect.edgeSampleSize())
    }

    @Test
    fun reflectedRow_putsBottomRowFirst() {
        val rows = (0..3).map { reflectedRow(it, 4) }
        assertEquals(listOf(3, 2, 1, 0), rows)
    }

    @Test
    fun comicEndSurface_keepsTextReadableOverWhite() {
        val base = comicEndSurface.compositeOver(Color.White)
        for (style in Style.entries) {
            for (dark in listOf(false, true)) {
                val c = momijiColors(Appearance(style = style), dark)
                val shine = if (c.shine == null) 0f else 0x17 / 255f
                val fill = Color.White.copy(alpha = shine)
                    .compositeOver(base)
                assertTrue(contrast(c.onHero, fill) >= 4.5f)
            }
        }
    }

    @Test
    fun comicDemand_keepsLastPictureOpenAtEnding() {
        val one = chapter("/one")
        val two = chapter("/two")
        val strip = Strip(listOf(one, two))
        val idx = strip.endingPictureIndex()
        val entries = strip.comicEntries()
        assertEquals(4, checkNotNull(idx))
        val loads = comicDemand(
            entries,
            5..5,
            emptyMap(),
            metered = false,
            endingPictureIndex = idx
        )
        assertEquals(entries.last(), loads.first().entry)
        assertTrue(loads.first().openForReading)
        val join = comicDemand(entries, 2..2, emptyMap(), false, idx)
        assertTrue(join.isEmpty())
    }

    private fun chapter(path: String) = ReadyChapter(
        ChapterPath(path),
        path,
        listOf(ChapterBlock.Picture(picture, isComic = true))
    )
}
