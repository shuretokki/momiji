package io.github.shuretokki.sonnet.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.sonnet.appearance.Appearance
import io.github.shuretokki.sonnet.appearance.Scheme
import io.github.shuretokki.sonnet.appearance.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SonnetColorsTest {
    @Test
    fun contrastMeetsWcagAa() {
        val flags = listOf(false, true)
        val fixed = Scheme.entries.filter { it != Scheme.Wallpaper }
        for (s in fixed) {
            for (style in Style.entries) {
                for (dark in flags) {
                    for (black in flags) {
                        val c = sonnetColors(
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
    fun flatChangesOnlyCrispDark() {
        for (style in Style.entries) {
            for (dark in listOf(false, true)) {
                val look = Appearance(style = style)
                val plain = sonnetColors(look, dark)
                val flat = sonnetColors(look.copy(flat = true), dark)
                if (style == Style.Crisp && dark) {
                    assertNull(flat.shine)
                    assertEquals(flat.outline.top, flat.outline.bottom)
                    assertTrue(flat.hasEdge)
                } else {
                    assertEquals(plain, flat)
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
