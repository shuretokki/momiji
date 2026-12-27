package io.github.shuretokki.sonnet.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HEADER = "| Change | Moves by | Less motion | State |"
private const val DIVIDER = "|---|---|---|---|"
private const val COLUMN_COUNT = 4

class MotionPageTest {
    private val page = File("../../docs/android/motion.md").readText()

    @Test
    fun motionPage_rowsHaveKnownStatesAndReasons() {
        val rows = page.lineSequence().map { it.trim() }.filter {
            it.startsWith('|') && it != HEADER && it != DIVIDER
        }.toList()
        assertTrue("Add motion rows.", rows.isNotEmpty())
        val known = setOf("done", "gap", "check")
        val bad = rows.filter { row ->
            val cells = row.removeSurrounding("|")
                .split('|').map { it.trim() }
            val state = cells.last()
            val why = state.removePrefix("instant — ")
            cells.size != COLUMN_COUNT || cells.any { it.isEmpty() } ||
                (state !in known && (why == state || why.isBlank()))
        }
        assertEquals("Fix motion rows.", emptyList<String>(), bad)
    }

    @Test
    fun motionPage_namedPartsAndSpringsExist() {
        val decl = Regex(
            "^(?:internal )?(?:fun|val) (?:<[^>]+> )?" +
                "(?:Modifier\\.)?(\\w+)(?=[(< :>=])",
            RegexOption.MULTILINE
        )
        val names = File("src/main/kotlin").walk()
            .filter { it.parentFile?.name == "design" }
            .filter { it.extension == "kt" }
            .flatMap { decl.findAll(it.readText()) }
            .map { it.groupValues[1] }.toSet()
        val bad = Regex("`([^`]+)`").findAll(page)
            .map { it.groupValues[1] }.toSet() - names
        assertEquals("Fix motion names.", emptySet<String>(), bad)
    }
}
