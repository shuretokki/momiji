package io.github.shuretokki.momiji.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleCoverTest {
    @Test
    fun titleHue_staysEqualForEqualTitles() {
        assertEquals(titleHue("Clockwork"), titleHue(" Clockwork "))
        val hues = ('a'..'z').map { titleHue("Novel $it") }
        assertTrue(hues.all { it in 0f..<360f })
        assertTrue(hues.distinct().size > 1)
    }

    @Test
    fun titleLetter_skipsSignsAndSpaces() {
        assertEquals("C", titleLetter(" [clockwork]"))
        assertEquals("7", titleLetter("7th Bell"))
        assertEquals("\u6708", titleLetter("\u300A\u6708"))
        assertEquals("", titleLetter("..."))
    }
}
