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
                val labels = TitleLabels(look, ListedKind(null), place)
                assertNull(labels.spokenKind)
                val comic = ListedKind(TitleKind.Comic)
                val novel = ListedKind(TitleKind.Novel)
                assertEquals(
                    TitleKind.Comic,
                    labels.copy(shownKind = comic).spokenKind
                )
                assertEquals(
                    TitleKind.Novel.takeIf { look == KindLabel.Above },
                    labels.copy(shownKind = novel).spokenKind
                )
                val kind = TitleKind.Comic.shownWhen(false)
                assertNull(labels.copy(shownKind = kind).spokenKind)
            }
        }
    }
}
