package io.github.shuretokki.momiji.home

import io.github.shuretokki.momiji.R
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeNewsTest {
    @Test
    fun greeting_changesAtFiveNoonAndSix() {
        val hours = listOf(4, 5, 11, 12, 17, 18)
        assertEquals(
            listOf(
                R.string.good_evening,
                R.string.good_morning,
                R.string.good_morning,
                R.string.good_afternoon,
                R.string.good_afternoon,
                R.string.good_evening
            ),
            hours.map(::greeting)
        )
    }
}
