package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.sonnet.appearance.Scheme
import io.github.shuretokki.sonnet.appearance.Style
import io.github.shuretokki.sonnet.design.sonnetColors
import org.junit.Assert.assertTrue
import org.junit.Test

private const val EASY_CONTRAST = 7f
private const val GLARE = 0.05f

class ReaderBackgroundTest {
    @Test
    fun palette_keepsTextEasyToRead() {
        val app = sonnetColors(Style.Crisp, Scheme.Green, dark = true)
        for (choice in ReaderBackground.entries) {
            val (page, text) = choice.palette(app)
            val shades =
                listOf(page, text).map { it.luminance() + GLARE }
            val contrast = shades.max() / shades.min()
            assertTrue("$choice $contrast", contrast >= EASY_CONTRAST)
        }
    }
}
