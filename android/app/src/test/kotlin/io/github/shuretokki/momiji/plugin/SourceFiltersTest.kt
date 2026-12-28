package io.github.shuretokki.momiji.plugin

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceFiltersTest {
    @Test
    fun decodeSourceFilters_retainsOrderAndSkipsUnknownTypes() {
        val json = Json.parseToJsonElement(
            """
            {
              "text":{"type":"Text","label":"Author","value":"A"},
              "future":{"type":"Future","value":123},
              "sort":{"type":"Picker","label":"Sort","value":"a",
                "options":[{"label":"A","value":"a"}]},
              "tags":{"type":"Checkbox","label":"Tags","value":["a"],
                "options":[{"label":"A","value":"a"}]},
              "done":{"type":"Switch","label":"Done","value":false},
              "groups":{"type":"XCheckbox","label":"Groups",
                "value":{"exclude":["a"]},
                "options":[{"label":"A","value":"a"}]},
              "authors":{"type":"MultiText","label":"Authors",
                "value":["A","B"]}
            }
            """.trimIndent()
        )
        val opts = listOf(FilterOption("A", "a"))
        val want = listOf(
            "text" to SourceFilter.Text("Author", "A"),
            "sort" to SourceFilter.Picker("Sort", "a", opts),
            "tags" to SourceFilter.Checkbox("Tags", listOf("a"), opts),
            "done" to SourceFilter.Switch("Done", value = false),
            "groups" to SourceFilter.XCheckbox(
                "Groups",
                CheckboxSelection(exclude = listOf("a")),
                opts
            ),
            "authors" to
                SourceFilter.MultiText("Authors", listOf("A", "B"))
        )
        assertEquals(want, decodeSourceFilters(json).toList())
    }

    @Test
    fun decodeSourceFilters_keepsEachFieldOfPluginTypes() {
        val text = File("../../test/samples/filters.json").readText()
        val json = Json.parseToJsonElement(text)
        val read = decodeSourceFilters(json)
        assertEquals(json, sourceResultJson.encodeToJsonElement(read))
    }

    @Test
    fun popular_encodesOnlyFilterTypesAndValues() {
        val json = Json { classDiscriminator = "name" }
        val picks = mapOf(
            "tags" to SourceFilter.MultiText("Tags", listOf("romance"))
        )
        val call =
            PluginCall.Popular(1, true, encodeFilterValues(picks))
        val want = Json.parseToJsonElement(
            """
            {"name":"popularNovels","page":1,"latest":true,
             "filters":{"tags":{"type":"MultiText","value":["romance"]}}}
            """.trimIndent()
        )
        assertEquals(
            want,
            json.encodeToJsonElement(PluginCall.serializer(), call)
        )
    }
}
