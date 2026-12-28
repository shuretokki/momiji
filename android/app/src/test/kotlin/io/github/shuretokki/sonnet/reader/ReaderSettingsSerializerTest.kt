package io.github.shuretokki.sonnet.reader

import io.github.shuretokki.sonnet.appearance.Typeface
import io.github.shuretokki.sonnet.reader.comic.ComicColor
import io.github.shuretokki.sonnet.reader.comic.ComicSettings
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderSettingsSerializerTest {
    @Test
    fun serializer_roundTrip() = runBlocking {
        val want = ReaderSettings(
            background = ReaderBackground.entries.last(),
            font = Typeface.Outfit,
            textSizeSp = 24,
            lineSpacing = 2f,
            marginDp = 36,
            alignment = ReaderAlignment.Start,
            fullScreen = false,
            boldWordStarts = true,
            layout = ReaderLayout.Web,
            ending = ChapterEnding.Pull,
            paragraphSpacing = 0.5f,
            letterSpacing = 4,
            footer = false,
            keepScreenOn = false,
            volumeKeys = true,
            knowsControls = true,
            custom = CustomPage(120, 30, 40),
            comic = ComicSettings(70, 12, ComicColor.Black, 25)
        )
        val buf = ByteArrayOutputStream()
        ReaderSettingsSerializer.writeTo(want, buf)
        val got = ReaderSettingsSerializer.readFrom(
            buf.toByteArray().inputStream()
        )
        assertEquals(want, got)
    }

    @Test
    fun serializer_defaultsUnknownSettings() = runBlocking {
        val text = """
            {"background":"Future","font":"Future","edges":"Future",
             "layout":"Future","ending":"Future","textSizeSp":null,
             "footer":null,"custom":null}
        """.trimIndent()
        val got = ReaderSettingsSerializer.readFrom(
            text.byteInputStream()
        )
        assertEquals(ReaderSettingsSerializer.defaultValue, got)
    }

    @Test
    fun serializer_loadsOlderReaderJson() = runBlocking {
        val legacy = """
            {"background":"Paper","font":"Outfit","textSizeSp":23,
             "lineSpacing":1.9,"marginDp":36,"ending":"Pull",
             "fullScreen":false,"volumeKeys":true}
        """.trimIndent()
        val got = ReaderSettingsSerializer.readFrom(
            legacy.byteInputStream()
        )
        assertEquals(
            ReaderSettings(
                background = ReaderBackground.Paper,
                font = Typeface.Outfit,
                textSizeSp = 23,
                lineSpacing = 1.9f,
                marginDp = 36,
                ending = ChapterEnding.Pull,
                fullScreen = false,
                volumeKeys = true
            ),
            got
        )
        val base = ComicSettings(100, 0, ComicColor.App, 0)
        assertEquals(base, got.comic)
    }

    @Test
    fun serializer_keepsNovelSettings() = runBlocking {
        val saved = """
            {"textSizeSp":24,"layout":"Web","paragraphSpacing":0.5,
             "background":"Paper","comic":{"widthPercent":150,
             "gapDp":-8,"dimPercent":80,"color":"Black"}}
        """.trimIndent()
        val got = ReaderSettingsSerializer.readFrom(
            saved.byteInputStream()
        )
        val comic = ComicSettings(100, 0, ComicColor.Black, 60)
        assertEquals(comic, got.comic)
        assertEquals(
            ReaderSettings(
                textSizeSp = 24,
                layout = ReaderLayout.Web,
                paragraphSpacing = 0.5f,
                background = ReaderBackground.Paper
            ),
            got.copy(comic = ComicSettings())
        )
    }

    @Test
    fun clamped_boundsWidthGapAndDimming() {
        val settings = ComicSettings(0, 100, dimPercent = -1)
        assertEquals(ComicSettings(50, 32), settings.clamped())
    }
}
