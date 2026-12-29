package io.github.shuretokki.momiji.source

import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.plugin.TitleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleLabelsTest {
    @Test
    fun spokenKind_suppliesAtMostOneKindForEveryLookAndPlace() {
        for (look in KindLabel.entries) {
            for (place in TitleLabelPlace.entries) {
                val labels = TitleLabels(look, null, place)
                assertNull(labels.spokenKind)
                assertEquals(
                    TitleKind.Comic,
                    labels.copy(kind = TitleKind.Comic).spokenKind
                )
                assertEquals(
                    TitleKind.Novel.takeIf { look == KindLabel.Above },
                    labels.copy(kind = TitleKind.Novel).spokenKind
                )
            }
        }
    }
}
