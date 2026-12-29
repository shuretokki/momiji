package io.github.shuretokki.momiji.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

private val part = Regex(
    """^(?:internal )?fun (?:<\w+> )?""" +
        """(?:(?:Modifier|LazyListScope|LazyGridScope)\.)?(\w+)\(""",
    RegexOption.MULTILINE
)

/** Parts that have nothing to show, with a reason. */
private val unseen = mapOf(
    "NoticeAboveSheet" to "MomijiSheet draws it",
    "SheetGroups" to "PersistentSheet draws it",
    "activeSheetGroup" to "selects a sheet group from scroll position",
    "PlainWeight" to "MomijiTheme applies it",
    "RecoloredTheme" to "only changes colors",
    "MomijiTheme" to "wraps every sample",
    "MainPage" to "a whole page",
    "SingleLineTextField" to "SearchField and EntryField hold it",
    "coverTravel" to "needs two pages",
    "featuredCover" to "needs two pages",
    "overCover" to "needs two pages",
    "sharedCover" to "needs two pages",
    "keyedItemsIndexed" to "same as keyedItems",
    "options" to "names a long press",
    "quickLook" to "names a long press",
    "undo" to "names an action",
    "pageSlide" to "needs two pages",
    "paletteFor" to "feeds colors",
    "paletteSeed" to "feeds colors",
    "momijiColors" to "feeds colors",
    "wallpaperAccent" to "feeds colors",
    "rememberFontFamily" to "feeds text styles",
    "dimUnless" to "parts that are off use it",
    "pressWhen" to "parts that can be off use it",
    "fieldDecorator" to "SearchField and EntryField hold it",
    "titleBrush" to "titleCover draws it",
    "titleHue" to "titleCover draws it",
    "titleLetter" to "titleCover draws it",
    "shapeHeight" to "sets a height"
)

private const val STATE_COUNT = 6

class GallerySamplesTest {
    private val page = File("../../docs/android/parts.md").readText()
    private val parts = File("src/main/kotlin").kotlinFiles()
        .filter { it.parentFile?.name == "design" }
        .flatMap { file -> part.findAll(file.readText()) }
        .map { it.groupValues[1] }.toSet()

    @Test
    fun designParts_haveSample() {
        val gallery = File("src/gallery/kotlin").kotlinFiles()
            .joinToString("\n") { it.readText() }
        val missing = (parts - unseen.keys)
            .filterNot { Regex("\\b$it\\b") in gallery }
        assertEquals(
            "Add a sample with a note to src/gallery.",
            emptyList<String>(),
            missing
        )
    }

    @Test
    fun unseenParts_stillExist() =
        assertEquals(emptySet<String>(), unseen.keys - parts)

    @Test
    fun partsPage_namesEachPart() {
        val named = Regex("`([A-Z]\\w+)`").findAll(page)
            .map { it.groupValues[1] }.toSet()
        val shown = (parts - unseen.keys)
            .filter { it.first().isUpperCase() }.toSet()
        assertEquals("Update docs/android/parts.md.", shown, named)
    }

    @Test
    fun partsPage_fillsEachState() {
        val states = setOf("yes", "later", "no")
        val wrong = page.lines().filter { it.startsWith("| `") }
            .filterNot { line ->
                val cells = line.trim('|').split("|").drop(1)
                cells.size == STATE_COUNT &&
                    cells.all { it.trim() in states }
            }
        assertEquals(emptyList<String>(), wrong)
    }

    private fun File.kotlinFiles() =
        walk().filter { it.extension == "kt" }
}
