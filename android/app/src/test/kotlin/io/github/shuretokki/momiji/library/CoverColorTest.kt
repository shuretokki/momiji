package io.github.shuretokki.momiji.library

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverColorTest {
    @Test
    fun coverColor_solid() {
        val blue = 0xFF224488.toInt()
        assertEquals(blue, coverColor(IntArray(64) { blue }))
    }

    @Test
    fun coverColor_whiteWithAccent() {
        val red = 0xFF993344.toInt()
        val px = IntArray(1024) { Color.White.toArgb() }
        px[0] = red
        assertEquals(red, coverColor(px))
    }

    @Test
    fun coverColor_gray() {
        val px = intArrayOf(0xFF666666.toInt(), 0xFF444444.toInt())
        assertEquals(0xFF555555.toInt(), coverColor(px))
    }

    @Test
    fun coverColor_empty() {
        assertNull(coverColor(intArrayOf()))
        assertNull(coverColor(intArrayOf(0x00FF0000)))
    }

    @Test
    fun coverColor_limitsLightness() {
        for (argb in listOf(0xFFFFFFFF, 0xFFFFFF00, 0xFF00FF00)) {
            val color =
                checkNotNull(coverColor(intArrayOf(argb.toInt())))
            assertTrue(
                1.05f / (Color(color).luminance() + 0.05f) >= 4.5f
            )
        }
    }
}
