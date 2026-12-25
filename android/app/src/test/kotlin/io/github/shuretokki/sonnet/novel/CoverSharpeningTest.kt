package io.github.shuretokki.sonnet.novel

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverSharpeningTest {
    @Test
    fun flatColorStaysFlat() {
        val color = 0xff35678c.toInt()
        val cover = enlargeCover(IntArray(6) { color }, 2, 3, 8)
        assertArrayEquals(IntArray(96) { color }, cover)
    }

    @Test
    fun edgeGainsContrast() {
        val cover = enlargeCover(edge(80, 176), 8, 2, 8)
        assertTrue(blue(cover[3]) < 80)
        assertTrue(blue(cover[4]) > 176)
    }

    @Test
    fun enlargedCoverKeepsAspectRatio() {
        val cover = enlargeCover(IntArray(24), 4, 6, 10)
        assertEquals(150, cover.size)
    }

    @Test
    fun smallDifferencesStayBelowThreshold() {
        val src = edge(126, 129)
        assertArrayEquals(src, enlargeCover(src, 8, 2, 8))
    }

    @Test
    fun alphaSurvivesSharpening() {
        val src = edge(80, 176).map { it and 0x7fffffff }.toIntArray()
        val cover = enlargeCover(src, 8, 2, 16)
        assertTrue(cover.all { it ushr 24 == 127 })
    }

    private fun edge(dark: Int, light: Int) = IntArray(16) {
        val gray = if (it % 8 < 4) dark else light
        0xff000000.toInt() or (gray * 0x010101)
    }

    private fun blue(px: Int) = px and 0xff
}
