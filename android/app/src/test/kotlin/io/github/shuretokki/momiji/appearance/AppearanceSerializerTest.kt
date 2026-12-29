package io.github.shuretokki.momiji.appearance

import androidx.datastore.core.CorruptionException
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceSerializerTest {
    @Test
    fun serializer_roundTrip() = runBlocking {
        val want = Appearance(
            mode = Mode.Dark,
            style = Style.Soft,
            corners = Corners.Square,
            scheme = Scheme.Purple,
            navigation = NavigationStyle.Bar,
            black = true,
            flat = true,
            font = Typeface.Outfit,
            textPercent = 120,
            start = StartPage.Library,
            lessMotion = true,
            vibration = false,
            kindLabel = KindLabel.Icon,
            homeTop = HomeTop.Card
        )
        val buf = ByteArrayOutputStream()
        AppearanceSerializer.writeTo(want, buf)
        val got = AppearanceSerializer.readFrom(
            buf.toByteArray().inputStream()
        )
        assertEquals(want, got)
    }

    @Test
    fun serializer_emptyObjectUsesDefaults() = runBlocking {
        val got = AppearanceSerializer.readFrom(
            "{}".byteInputStream()
        )
        assertEquals(Appearance(), got)
        assertEquals(KindLabel.Above, got.kindLabel)
        assertEquals(HomeTop.Cover, got.homeTop)
        assertEquals(NavigationStyle.Split, got.navigation)
    }

    @Test
    fun serializer_migratesNavigationAndKeepsSettings() = runBlocking {
        val cases = mapOf(
            "Label" to NavigationStyle.Pages,
            "Dock" to NavigationStyle.Pages,
            "Pages" to NavigationStyle.Pages,
            "Split" to NavigationStyle.Split,
            "Bar" to NavigationStyle.Bar
        )
        for ((name, style) in cases) {
            val json = """
                {"navigation":"$name","mode":"Dark","start":"Browse"}
            """.trimIndent()
            val got = AppearanceSerializer.readFrom(
                json.byteInputStream()
            )
            assertEquals(
                name,
                Appearance(
                    mode = Mode.Dark,
                    navigation = style,
                    start = StartPage.Browse
                ),
                got
            )
            val buf = ByteArrayOutputStream()
            AppearanceSerializer.writeTo(got, buf)
            val saved = Json.parseToJsonElement(
                buf.toByteArray().decodeToString()
            ).jsonObject
            assertEquals(
                name,
                style.name,
                saved.getValue("navigation").jsonPrimitive.content
            )
        }
    }

    @Test
    fun serializer_ignoresUnknownKey() = runBlocking {
        val text = """{"mode":"Dark","future":true}"""
        val got = AppearanceSerializer.readFrom(
            text.byteInputStream()
        )
        assertEquals(Appearance(mode = Mode.Dark), got)
    }

    @Test
    fun serializer_defaultsUnknownEnum() = runBlocking {
        val text = """{"mode":"Dark","scheme":"Orange","black":true}"""
        val got = AppearanceSerializer.readFrom(
            text.byteInputStream()
        )
        assertEquals(Appearance(mode = Mode.Dark, black = true), got)
    }

    @Test(expected = CorruptionException::class)
    fun serializer_rejectsMalformedJson() = runBlocking {
        val _ = AppearanceSerializer.readFrom("{".byteInputStream())
    }

    @Test
    fun serializer_defaultsUnknownSettings() = runBlocking {
        val text = """
            {"mode":"Future","style":"Future","corners":"Future",
             "scheme":"Future","navigation":"Future","font":"Future",
             "start":"Future","black":null,"flat":null,"textPercent":null,
             "lessMotion":null,"vibration":null,"kindLabel":"Future"}
        """.trimIndent()
        val got = AppearanceSerializer.readFrom(text.byteInputStream())
        assertEquals(AppearanceSerializer.defaultValue, got)
    }

    @Test(expected = CorruptionException::class)
    fun serializer_rejectsMalformedUtf8() = runBlocking {
        val bytes = "{\"future\":\"".encodeToByteArray() +
            byteArrayOf(0xFF.toByte()) + "\"}".encodeToByteArray()
        val _ = AppearanceSerializer.readFrom(bytes.inputStream())
    }
}
