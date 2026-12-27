package io.github.shuretokki.sonnet.speed.benchmark

import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val STARTUP_ITERATIONS = 10
private const val FRAME_ITERATIONS = 5

internal const val TARGET_PACKAGE = "io.github.shuretokki.sonnet.speed"
private const val LONG_NOVEL_TITLE = "A Long Novel"
private const val COMIC_TITLE = "B Sample Comic"
private const val TEXT_NOVEL_TITLE = "C Text Sample"

@LargeTest
@RunWith(AndroidJUnit4::class)
class SpeedJourneys {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Before
    fun clearSamples() {
        val app = InstrumentationRegistry.getInstrumentation()
        val res = UiDevice.getInstance(app)
            .executeShellCommand("pm clear $TARGET_PACKAGE")
        check(res.trim() == "Success") { res }
    }

    @Test
    fun coldStart() = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        iterations = STARTUP_ITERATIONS,
        startupMode = StartupMode.COLD,
        setupBlock = {
            if (iteration == 0) openHome()
            pressHome()
        }
    ) {
        startActivityAndWait()
    }

    @Test
    fun scrollHome() = measureFrames(
        setup = {
            openHome()
            val _ = revealElement(By.textStartsWith("Popular Sample "))
            openHome()
        }
    ) {
        scrollContent()
    }

    @Test
    fun openLongNovel() = measureFrames(
        setup = {
            openSavedNovels()
            val _ = awaitElement(By.text(LONG_NOVEL_TITLE))
        }
    ) {
        awaitElement(By.text(LONG_NOVEL_TITLE)).click()
        val _ = awaitElement(By.text("Read").enabled(true))
        device.waitForIdle()
    }

    @Test
    fun scrollLongChapter() = measureFrames(
        setup = {
            openFirstChapter(TEXT_NOVEL_TITLE)
            val first = By.textStartsWith("Sample paragraph 1.")
            val _ = awaitElement(first)
        }
    ) {
        scrollContent()
    }

    @Test
    fun scrollComic() = measureFrames(
        setup = {
            openFirstChapter(COMIC_TITLE)
            val _ = awaitElement(By.desc("Chapter picture"))
        }
    ) {
        scrollContent()
    }

    private fun measureFrames(
        setup: MacrobenchmarkScope.() -> Unit,
        measure: MacrobenchmarkScope.() -> Unit
    ) = benchmarkRule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        iterations = FRAME_ITERATIONS,
        setupBlock = setup,
        measureBlock = measure
    )
}
