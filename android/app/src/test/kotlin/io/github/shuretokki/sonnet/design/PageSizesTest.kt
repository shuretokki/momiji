package io.github.shuretokki.sonnet.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

private val rawSize =
    Regex("""(?<![\w.])(?!0\.dp)([\d.]+|\(-[\d.]+\))\.dp\b""")
private val rawFade = Regex("""\balpha = 0?\.\d|\.alpha\(0?\.\d""")
private val rawColor = Regex(
    """\bColor\((color = )?\d""" +
        """|\bColor\.(Red|Green|Blue|Yellow|Cyan|Magenta|\w*Gray)\b"""
)
private val namedConstant =
    Regex("""^\s*(private |internal )?val [A-Z_]+ =""")

// each reading theme is a pair of colors of its own.
private const val READING_THEMES = "ReaderBackground.kt"

class PageSizesTest {
    @Test
    fun pages_useSharedSizesAndColors() {
        val found = File("src/main/kotlin").walk()
            .filter { it.extension == "kt" && "design" !in it.path }
            .flatMap { file -> file.findings() }
            .toList()
        assertEquals(
            "Use names from design/Sizes.kt, Dimens or SonnetTheme. " +
                "Name a size that fits one page only.",
            emptyList<String>(),
            found
        )
    }

    @Test
    fun rawValues_areFound() {
        val bad = listOf(
            "Modifier.padding(14.dp)",
            "Modifier.offset(y = (-12).dp)",
            "Modifier.alpha(.5f)",
            "page.copy(alpha = 0.3f)",
            "Color(color = 0xFF000000)",
            "Color(255, 0, 0)",
            "Color.Red"
        )
        val good = listOf(
            "private val DOT_SIZE = 28.dp",
            "padding(0.dp)",
            "page.copy(alpha = 0f)",
            "Modifier.size(IconSize.small)",
            "(settings.spacing / 2).dp",
            "Color.Transparent"
        )
        assertEquals(
            bad,
            (bad + good).filter { it.isRaw(colors = true) }
        )
    }

    private fun File.findings() = readLines().withIndex()
        .filter { (_, line) -> line.isRaw(name != READING_THEMES) }
        .map { (idx, line) -> "$name:${idx + 1} ${line.trim()}" }

    private fun String.isRaw(colors: Boolean) =
        namedConstant !in this && (
            rawSize in this || rawFade in this ||
                (colors && rawColor in this)
            )
}
