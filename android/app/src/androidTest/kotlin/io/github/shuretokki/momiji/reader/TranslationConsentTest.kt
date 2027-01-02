package io.github.shuretokki.momiji.reader

import android.app.UiAutomation
import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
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
            UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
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
            val ctx = test.targetContext
            val estimate = ctx.getString(R.string.translate_consent)
            val mobile = ctx.getString(R.string.translate_mobile)
            val button = ctx.getString(action)
            val (noteBounds, switchBounds, buttonBounds) =
                ui.awaitConsentBounds(
                    ctx,
                    listOf(estimate, mobile, button)
                )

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

    private fun UiAutomation.awaitConsentBounds(
        ctx: Context,
        labels: List<String>
    ): List<Rect> {
        val allowed = labels + listOf(
            R.string.translate_menu,
            R.string.translate_chapter,
            R.string.translate_source,
            R.string.translate_target,
            R.string.translate_close,
            R.string.translate_error
        ).map(ctx::getString)
        val main = Handler(Looper.getMainLooper())
        val deadline =
            SystemClock.uptimeMillis() + ACCESSIBILITY_TIMEOUT_MS
        var pkg: String? = null
        var visible = emptyMap<String, Rect>()
        var window: Int? = null
        var previous = emptyList<Rect?>()
        var stableSince = 0L
        while (SystemClock.uptimeMillis() < deadline) {
            val root = rootInActiveWindow
            pkg = root?.packageName?.toString()
            visible = if (root != null && pkg == ctx.packageName) {
                buildMap { root.collectBounds(allowed, this) }
            } else {
                emptyMap()
            }
            val bounds = labels.map(visible::get)
            val now = SystemClock.uptimeMillis()
            if (now >= deadline) break
            // compose can expose clipped bounds during sheet opening.
            if (
                bounds.any { it == null } || bounds != previous ||
                root?.windowId != window
            ) {
                stableSince = now
            } else if (now - stableSince >= SHEET_SETTLE_MS) {
                return bounds.filterNotNull()
            }
            window = root?.windowId
            previous = bounds

            val frame = CountDownLatch(1)
            main.post {
                Choreographer.getInstance().postFrameCallback {
                    frame.countDown()
                }
            }
            val remaining = deadline - SystemClock.uptimeMillis()
            if (!frame.await(remaining, TimeUnit.MILLISECONDS)) break
        }
        error(
            "Consent labels did not settle. Root package: $pkg. " +
                "Missing: ${labels - visible.keys}. " +
                "Visible synthetic labels: ${visible.keys}."
        )
    }

    private fun AccessibilityNodeInfo.collectBounds(
        allowed: List<String>,
        bounds: MutableMap<String, Rect>
    ) {
        if (isVisibleToUser) {
            for (label in listOfNotNull(text, contentDescription)) {
                val name = label.toString()
                if (name in allowed && name !in bounds) {
                    val rect = Rect().also(::getBoundsInScreen)
                    if (!rect.isEmpty) bounds[name] = rect
                }
            }
        }
        for (idx in 0 until childCount) {
            val child = getChild(idx)
            if (child != null && child.windowId == windowId) {
                child.collectBounds(allowed, bounds)
            }
        }
    }
}

private const val SHEET_SETTLE_MS = 500L
private const val ACCESSIBILITY_TIMEOUT_MS = 5_000L
