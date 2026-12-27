package io.github.shuretokki.sonnet.design

import org.junit.Assert.assertEquals
import org.junit.Test

class SheetGroupsTest {
    private val starts = listOf(0, 200, 450, 700)

    @Test
    fun activeSheetGroup_atStart() {
        assertEquals(0, activeSheetGroup(starts, 0, 580))
        assertEquals(0, activeSheetGroup(starts, 0, 0))
    }

    @Test
    fun activeSheetGroup_atAndBetweenHeadings() {
        assertEquals(1, activeSheetGroup(starts, 449, 580))
        assertEquals(2, activeSheetGroup(starts, 450, 580))
    }

    @Test
    fun activeSheetGroup_atEndWithShortLastGroup() {
        assertEquals(2, activeSheetGroup(starts, 579, 580))
        assertEquals(3, activeSheetGroup(starts, 580, 580))
    }

    @Test
    fun activeSheetGroup_withOneGroup() {
        assertEquals(0, activeSheetGroup(listOf(0), 50, 100))
        assertEquals(0, activeSheetGroup(listOf(0), 100, 100))
    }
}
