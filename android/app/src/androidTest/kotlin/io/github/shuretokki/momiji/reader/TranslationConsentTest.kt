package io.github.shuretokki.momiji.reader

import android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.gallery.GalleryActivity
import io.github.shuretokki.momiji.plugin.ChapterPath
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TranslationConsentTest {
    @Test
    fun initial_showsEstimateAboveMobileDataAndTranslate() {
        assertConsentOrder(false, R.string.translate_action)
    }

    @Test
    fun retry_showsEstimateAboveMobileDataAndRetry() {
        assertConsentOrder(true, R.string.retry)
    }

    private fun assertConsentOrder(failed: Boolean, action: Int) {
        val test = InstrumentationRegistry.getInstrumentation()
        val ui = test.getUiAutomation(
            FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        )
        val prose = ChapterBlock.Paragraph(AnnotatedString("A sample."))
        val chapter = ReadyChapter(
            ChapterPath("/chapter"),
            "Chapter",
            listOf(prose)
        )
        val spot = Spot(chapter, 0, 1)
        val host = ActivityScenario.launch(GalleryActivity::class.java)
        host.use {
            val _ = it.onActivity { activity ->
                val state = TranslationState(spot)
                state.failed = failed
                val session = TranslationSession()
                session.shown = state
                activity.setContent {
                    MomijiTheme {
                        TranslationControl(
                            spot,
                            ReaderSettings(),
                            ReaderLinks({}, {}, {}, {}),
                            session
                        )
                    }
                }
            }
            ui.waitForIdle(SHEET_IDLE_MS, ACCESSIBILITY_TIMEOUT_MS)
            val root = checkNotNull(ui.rootInActiveWindow)
            val ctx = test.targetContext
            val estimate = ctx.getString(R.string.translate_consent)
            val mobile = ctx.getString(R.string.translate_mobile)
            val button = ctx.getString(action)
            val noteBounds = root.boundsOf(estimate)
            val switchBounds = root.boundsOf(mobile)
            val buttonBounds = root.boundsOf(button)

            assertTrue(
                "Expected pack estimate above mobile data",
                noteBounds.bottom <= switchBounds.top
            )
            assertTrue(
                "Expected mobile data above $button",
                switchBounds.bottom <= buttonBounds.top
            )
        }
    }

    private fun AccessibilityNodeInfo.boundsOf(label: String): Rect {
        val node = checkNotNull(findLabel(label)) {
            "Missing visible text: $label"
        }
        return Rect().also(node::getBoundsInScreen)
    }

    private fun AccessibilityNodeInfo.findLabel(
        label: String
    ): AccessibilityNodeInfo? {
        if (isVisibleToUser && text?.toString() == label) return this
        return (0 until childCount).firstNotNullOfOrNull {
            getChild(it)?.findLabel(label)
        }
    }
}

private const val SHEET_IDLE_MS = 500L
private const val ACCESSIBILITY_TIMEOUT_MS = 5_000L
