package io.github.shuretokki.sonnet.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val READABLE_CONTRAST = 4.5f

class ReaderBackgroundTest {
    @Test
    fun customPage_alwaysKeepsTextReadable() {
        for (hue in customHueDeg step 20) {
            for (strength in customPercent step 10) {
                for (brightness in customPercent step 5) {
                    val mix = CustomPage(hue, strength, brightness)
                    val (page, text) = mix.palette()
                    val seen = contrast(page, text)
                    assertTrue("$mix $seen", seen >= READABLE_CONTRAST)
                }
            }
        }
    }

    @Test
    fun clamped_keepsCustomPageInRange() {
        assertEquals(
            CustomPage(360, 0, 100),
            CustomPage(900, -4, 101).clamped()
        )
    }
}
