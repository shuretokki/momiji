package io.github.shuretokki.momiji.settings

import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.HomeTop
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.appearance.NavigationStyle
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SOURCE_ROOT =
    "src/main/kotlin/io/github/shuretokki/momiji"
private val settingLabelPattern = Regex(
    """\b(?:ChoiceSetting|LinkSetting|MenuSetting|StepSetting|""" +
        """SwitchSetting|SettingRow|Mix|Text)\(\s*""" +
        """(?:label\s*=\s*)?(?:stringResource\(\s*)?R\.string\.(\w+)"""
)

class SettingsInventoryTest {
    private val xml = File("src/main/res/values/strings.xml").readText()
    private val strings =
        Regex("""<string name="(\w+)">(.*?)</string>""")
            .findAll(xml).associate { match ->
                match.groupValues[1] to match.groupValues[2]
            }
    private val names = R.string::class.java.fields.associate {
        it.getInt(null) to it.name
    }

    @Test
    fun searchIndex_matchesPageLabels() {
        val pages = mapOf(
            null to labels(
                "settings/SettingsScreen",
                "settings/ClearSettings"
            ) - setOf(
                "reader",
                "comics",
                "appearance",
                "plugins",
                "hidden_novels",
                "version",
                "icons",
                "icons_credit",
                "backup_note"
            ),
            SettingsTopic.Reader to labels(
                "reader/ReaderSettingsScreen",
                "reader/Backgrounds",
                "reader/ReaderBehavior"
            ),
            SettingsTopic.Comics to labels(
                "reader/ComicSettingsScreen",
                "reader/ComicOptions",
                "reader/ReaderBehavior"
            ),
            SettingsTopic.Appearance to labels(
                "settings/AppearanceScreen",
                "settings/LauncherIconSetting"
            ),
            SettingsTopic.Plugins to pluginLabels()
        )
        val index = topicSettings.mapValues { (_, ids) ->
            ids.map(names::getValue).toSet()
        }
        assertEquals(pages, index)
    }

    @Test
    fun reference_matchesSettingsAndDefaults() {
        val rows = File("../../docs/android/settings.md").readLines()
            .filter { it.startsWith("| ") }.drop(1).map { row ->
                row.removeSurrounding("|").split('|').map { it.trim() }
            }
        assertTrue(
            rows.all { it.size == 5 && it.none(String::isBlank) }
        )
        val docs = rows.associate { (name, page, default) ->
            (page to name) to default
        }
        assertEquals(rows.size, docs.size)
        val keys = topicSettings.flatMap { (topic, ids) ->
            ids.map { text(topic.label) to text(it) }
        }.toSet()
        assertEquals(keys, docs.keys)
        val defaults = settingsDefaults(::choice, ::text)
            .flatMap { (topic, values) ->
                values.map { (id, value) ->
                    (text(topic.label) to text(id)) to value
                }
            }
        assertEquals(defaults.toMap(), docs)
    }

    @Test
    fun kindLabels_matchAppearanceChoiceOrder() {
        assertEquals(
            listOf(
                "Above name",
                "Beside chapter",
                "Word on cover",
                "Icon on cover"
            ),
            KindLabel.entries.map { choice("kind_labels", it.ordinal) }
        )
    }

    @Test
    fun homeTop_matchesAppearanceChoiceOrder() {
        assertEquals(
            listOf("Cover", "Card"),
            HomeTop.entries.map { choice("home_tops", it.ordinal) }
        )
    }

    @Test
    fun navigationStyles_matchAppearanceChoiceOrder() {
        val labels = mapOf(
            NavigationStyle.Split to "Pages and Continue",
            NavigationStyle.Label to "Label",
            NavigationStyle.Dock to "Icons",
            NavigationStyle.Bar to "Bar"
        )
        assertEquals(
            NavigationStyle.Split,
            NavigationStyle.entries.first()
        )
        for ((style, label) in labels) {
            assertEquals(
                label,
                choice(NAVIGATION_CHOICE_KEY, style.ordinal)
            )
        }
    }

    private fun text(id: Int) = strings.getValue(names.getValue(id))

    private fun choice(array: String, index: Int): String {
        val body = xml.substringAfter("<string-array name=\"$array\">")
            .substringBefore("</string-array>")
        return Regex("<item>(.*?)</item>").findAll(body)
            .elementAt(index).groupValues[1]
    }

    private fun labels(vararg files: String): Set<String> {
        val src = files.joinToString("\n", transform = ::source)
        val own = settingLabelPattern.findAll(src)
        val parts =
            sequenceOf("design/FontSetting", "settings/SchemeSetting")
                .filter { "${it.substringAfterLast('/')}(" in src }
                .flatMap { settingLabelPattern.findAll(source(it)) }
        return (own + parts).map { it.groupValues[1] }.toSet()
    }

    private fun pluginLabels(): Set<String> {
        val sheet = source("browse/PluginListsSheet")
            .substringAfter("private fun ListsHeading")
            .substringBefore("\n@Composable")
        val checks = Regex(
            """CheckButton\(\s*state\.status,\s*R\.string\.(\w+)"""
        )
        val labels = settingLabelPattern.findAll(sheet)
        return labels.map { it.groupValues[1] }.toSet() +
            checks.findAll(source("browse/PluginsScreen"))
                .map { it.groupValues[1] }.toSet()
    }

    private fun source(name: String) =
        File("$SOURCE_ROOT/$name.kt").readText()
}
