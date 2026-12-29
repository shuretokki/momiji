package io.github.shuretokki.momiji.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Scheme
import io.github.shuretokki.momiji.appearance.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MomijiColorsTest {
    @Test
    fun contrastMeetsWcagAa() {
        val flags = listOf(false, true)
        val fixed = Scheme.entries.filter { it != Scheme.Wallpaper }
        for (s in fixed) {
            for (style in Style.entries) {
                for (dark in flags) {
                    for (black in flags) {
                        val c = momijiColors(
                            Appearance(
                                style = style,
                                scheme = s,
                                black = black
                            ),
                            dark
                        )
                        val case = "$s $style dark=$dark black=$black"
                        assertContrast(
                            c.text,
                            c.page,
                            "$case page text"
                        )
                        assertContrast(
                            c.text,
                            c.card,
                            "$case card text"
                        )
                        assertContrast(c.action, c.page, "$case action")
                        assertContrast(
                            c.textSoft,
                            c.page,
                            "$case page soft text"
                        )
                        assertContrast(
                            c.textSoft,
                            c.card,
                            "$case card soft text"
                        )
                        for (ink in listOf(c.error, c.warning)) {
                            assertContrast(ink, c.page, "$case mark")
                            assertContrast(ink, c.card, "$case mark")
                        }
                        val fill =
                            listOf(c.heroStart, c.heroMiddle, c.heroEnd)
                                .filterNotNull().maxBy {
                                    it.luminance()
                                }
                        assertContrast(c.onHero, fill, "$case hero")
                    }
                }
            }
        }
    }

    @Test
    fun highlightChangesOnlyCrispDark() {
        for (style in Style.entries) {
            for (dark in listOf(false, true)) {
                val look = Appearance(style = style)
                val flat = momijiColors(look, dark)
                val lit = momijiColors(look.copy(flat = false), dark)
                if (style == Style.Crisp && dark) {
                    assertNull(flat.shine)
                    assertEquals(flat.outline.top, flat.outline.bottom)
                    assertTrue(flat.hasEdge)
                    assertNotNull(lit.shine)
                    assertNotEquals(lit.outline.top, lit.outline.bottom)
                } else {
                    assertEquals(flat, lit)
                }
            }
        }
    }

    private fun assertContrast(text: Color, fill: Color, case: String) {
        val a = text.luminance() + 0.05f
        val b = fill.luminance() + 0.05f
        val ratio = maxOf(a, b) / minOf(a, b)
        assertTrue("$case contrast was $ratio", ratio >= 4.5f)
    }
}
