package io.github.shuretokki.sonnet.reader

import io.github.shuretokki.sonnet.appearance.Typeface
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
            custom = CustomPage(120, 30, 40)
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
}
