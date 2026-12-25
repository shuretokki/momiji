package io.github.shuretokki.sonnet.novel

import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class NovelStateTest {
    @Test
    fun releaseDate_keepsTextItCannotRead() {
        fun date(text: String) =
            releaseDate(text, ZoneOffset.UTC, Locale.US)
        assertEquals("Oct 28, 2018", date("2018-10-28T21:34:43Z"))
        assertEquals("2 days ago", date("2 days ago"))
    }
}
