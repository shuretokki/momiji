package io.github.shuretokki.momiji.source

import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.plugin.TitleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleLabelsTest {
    @Test
    fun besideChapter_usesPlainWordWhenThereIsNoNote() {
        val places = listOf(
            TitleLabelPlace.TextRow,
            TitleLabelPlace.TileWithoutNote
        )
        for (place in places) {
            val label = TitleLabels(
                KindLabel.Beside,
                TitleKind.Comic,
                place
            )
            assertEquals(
                TitlePrefix.Word,
                label.prefix(beforeName = true)
            )
            assertNull(label.prefix(beforeName = false))
        }
    }

    @Test
    fun besideChapter_usesPlainWordBelowDetailHeading() {
        val label = TitleLabels(
            KindLabel.Beside,
            TitleKind.Comic,
            TitleLabelPlace.DetailHeading
        )
        assertNull(label.prefix(beforeName = true))
        assertEquals(TitlePrefix.Word, label.prefix(beforeName = false))
    }

    @Test
    fun besideChapter_usesIconOnlyBeforeChapterNotes() {
        val places = listOf(
            TitleLabelPlace.TileWithNote,
            TitleLabelPlace.Row,
            TitleLabelPlace.TextRowWithNote,
            TitleLabelPlace.Heading
        )
        for (place in places) {
            val label = TitleLabels(
                KindLabel.Beside,
                TitleKind.Comic,
                place
            )
            assertNull(label.prefix(beforeName = true))
            assertEquals(
                TitlePrefix.Icon,
                label.prefix(beforeName = false, hasChapter = true)
            )
            assertEquals(
                TitlePrefix.Word,
                label.prefix(beforeName = false)
            )
        }
    }

    @Test
    fun textRowWithNote_keepsWordAndIconLooksBeforeName() {
        val label = TitleLabels(
            KindLabel.Word,
            TitleKind.Comic,
            TitleLabelPlace.TextRowWithNote
        )
        val icon = label.copy(look = KindLabel.Icon)
        assertEquals(
            TitlePrefix.WordWithSeparator,
            label.prefix(beforeName = true)
        )
        assertEquals(TitlePrefix.Icon, icon.prefix(beforeName = true))
        assertNull(label.prefix(beforeName = false, hasChapter = true))
        assertNull(icon.prefix(beforeName = false, hasChapter = true))
    }

    @Test
    fun spokenKind_suppliesAtMostOneKindForEveryLookAndPlace() {
        for (look in KindLabel.entries) {
            for (place in TitleLabelPlace.entries) {
                val labels = TitleLabels(look, null, place)
                assertNull(labels.spokenKind)
                assertNull(labels.prefix(beforeName = true))
                assertNull(
                    labels.prefix(beforeName = false, hasChapter = true)
                )
                assertEquals(
                    TitleKind.Comic,
                    labels.copy(kind = TitleKind.Comic).spokenKind
                )
                val novel = labels.copy(kind = TitleKind.Novel)
                assertEquals(
                    TitleKind.Novel.takeIf { look == KindLabel.Above },
                    novel.spokenKind
                )
                assertNull(novel.prefix(beforeName = true))
                assertNull(
                    novel.prefix(beforeName = false, hasChapter = true)
                )
            }
        }
    }
}
