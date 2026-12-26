package io.github.shuretokki.sonnet.design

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
    "NoticeAboveSheet" to "SonnetSheet draws it",
    "PlainWeight" to "SonnetTheme applies it",
    "RecoloredTheme" to "only changes colors",
    "SonnetTheme" to "wraps every sample",
    "MainPage" to "a whole page",
    "SingleLineTextField" to "SearchField and EntryField hold it",
    "coverTravel" to "needs two pages",
    "overCover" to "needs two pages",
    "sharedCover" to "needs two pages",
    "keyedItemsIndexed" to "same as keyedItems",
    "options" to "names a long press",
    "quickLook" to "names a long press",
    "undo" to "names an action",
    "pageSlide" to "needs two pages",
    "paletteFor" to "feeds colors",
    "paletteSeed" to "feeds colors",
    "sonnetColors" to "feeds colors",
    "wallpaperAccent" to "feeds colors",
    "rememberFontFamily" to "feeds text styles",
    "stiffness" to "feeds springs",
    "titleBrush" to "titleCover draws it",
    "titleHue" to "titleCover draws it",
    "titleLetter" to "titleCover draws it",
    "shapeHeight" to "sets a height"
)

class GallerySamplesTest {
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

    private fun File.kotlinFiles() =
        walk().filter { it.extension == "kt" }
}
