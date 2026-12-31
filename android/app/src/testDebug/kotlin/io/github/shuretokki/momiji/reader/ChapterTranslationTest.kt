package io.github.shuretokki.momiji.reader

import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterTranslationTest {
    @Test
    fun mobileConsentAppliesToOneRequest() {
        assertTrue(packConditions(mobile = false).isWifiRequired)
        assertFalse(packConditions(mobile = true).isWifiRequired)
        assertTrue(packConditions(mobile = false).isWifiRequired)
    }

    @Test
    fun retainsBlockRolesAndOriginalText() {
        val original = AnnotatedString("one")
        val result = AnnotatedString("satu")
        val input = listOf(
            ChapterBlock.Heading(original),
            ChapterBlock.Quote(original),
            ChapterBlock.Separator,
            ChapterBlock.Paragraph(original)
        )
        val translated = runBlocking {
            input.map { block ->
                block.translated {
                    assertEquals("one", it)
                    "satu"
                }
            }
        }
        assertEquals(ChapterBlock.Heading(result), translated.first())
        assertEquals(ChapterBlock.Quote(result), translated[1])
        assertSame(ChapterBlock.Separator, translated[2])
        assertEquals(ChapterBlock.Paragraph(result), translated.last())
        assertEquals(ChapterBlock.Paragraph(original), input.last())
    }

    @Test
    fun boundsLongRequestsWithoutSplittingSurrogatePairs() {
        val text = "a".repeat(999) + "🌸" + " b".repeat(800)
        val block = ChapterBlock.Paragraph(AnnotatedString(text))
        val calls = mutableListOf<String>()
        val translated = runBlocking {
            block.translated {
                calls += it
                it
            }
        }
        assertEquals(block, translated)
        assertTrue(calls.size > 1)
        for (part in calls) {
            assertTrue(part.length in 1..1_000)
            assertTrue(!part.first().isLowSurrogate())
            assertTrue(!part.last().isHighSurrogate())
        }
    }

    @Test(expected = CancellationException::class)
    fun cancellationPropagates() {
        val block = ChapterBlock.Quote(AnnotatedString("quote"))
        runBlocking {
            val _ = block.translated { throw CancellationException() }
        }
    }
}
