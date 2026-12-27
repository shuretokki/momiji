package io.github.shuretokki.sonnet.speed.benchmark

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

private const val ELEMENT_TIMEOUT_MS = 10_000L
private const val SWIPE_STEPS = 30
private const val REVEAL_SWIPES = 6
private const val MEASURED_SWIPES = 3

internal fun MacrobenchmarkScope.openHome() {
    startActivityAndWait { intent ->
        val _ = intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK
        )
    }
    val _ = awaitElement(By.text("Home"))
}

internal fun MacrobenchmarkScope.openSavedNovels() {
    openHome()
    awaitElement(By.text("Library")).click()
    awaitElement(By.text("All novels")).click()
}

internal fun MacrobenchmarkScope.openFirstChapter(title: String) {
    openSavedNovels()
    awaitElement(By.text(title)).click()
    val label = Pattern.compile("Read|Continue")
    val _ = awaitElement(By.text(label).enabled(true))
    revealElement(By.text("Chapter 1")).click()
}

internal fun MacrobenchmarkScope.awaitElement(
    selector: BySelector
): UiObject2 = checkNotNull(
    device.wait(Until.findObject(selector), ELEMENT_TIMEOUT_MS)
) {
    "Expected $selector in $TARGET_PACKAGE"
}

internal fun MacrobenchmarkScope.revealElement(
    selector: BySelector
): UiObject2 {
    repeat(REVEAL_SWIPES) {
        device.findObject(selector)?.let { return it }
        swipeUp()
        device.waitForIdle()
    }
    return awaitElement(selector)
}

internal fun MacrobenchmarkScope.scrollContent() {
    repeat(MEASURED_SWIPES) { swipeUp() }
    device.waitForIdle()
}

private fun MacrobenchmarkScope.swipeUp() {
    val x = device.displayWidth / 2
    val h = device.displayHeight
    check(device.swipe(x, h * 3 / 4, x, h / 3, SWIPE_STEPS))
}
