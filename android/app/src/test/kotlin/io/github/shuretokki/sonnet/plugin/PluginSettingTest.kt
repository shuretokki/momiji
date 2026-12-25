package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PluginSettingTest {
    @Test
    fun pluginSetting_decodesEachKind() {
        val text = """{
            "hide":{"type":"Switch","label":"Hide","value":false},
            "user":{"type":"Text","label":"User","value":""},
            "sort":{"type":"Select","label":"Sort","value":"new",
            "options":[{"label":"Newest","value":"new"}]}}"""
        val options = listOf(FilterOption("Newest", "new"))
        val want = mapOf(
            "hide" to PluginSetting.Switch("Hide", false),
            "user" to PluginSetting.Text("User", ""),
            "sort" to PluginSetting.Select("Sort", "new", options)
        )
        assertEquals(
            want,
            sourceResultJson
                .decodeFromString<Map<String, PluginSetting>>(text)
        )
    }

    @Test
    fun settingValue_keepsTextApartFromBooleans() {
        assertEquals(true, JsonPrimitive(true).settingBoolean())
        assertNull(JsonPrimitive("true").settingBoolean())
        assertEquals("true", JsonPrimitive("true").settingText())
        assertNull(JsonPrimitive(true).settingText())
    }
}
