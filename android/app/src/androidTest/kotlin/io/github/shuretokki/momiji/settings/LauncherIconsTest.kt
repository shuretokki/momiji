package io.github.shuretokki.momiji.settings

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.shuretokki.momiji.MainActivity
import io.github.shuretokki.momiji.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherIconsTest {
    private val test = InstrumentationRegistry.getInstrumentation()
    private val ctx = test.targetContext
    private val pm = ctx.packageManager
    private val main = ComponentName(ctx, MainActivity::class.java)
    private val aliases = LauncherIcon.entries.associateWith {
        val pkg = main.className.substringBeforeLast('.')
        ComponentName(ctx.packageName, "$pkg.${it.alias}")
    }

    @Test
    fun select_updatesLauncherAndNewInstancesReadSelection() {
        test.runOnMainSync {
            val saved = aliases.values.associateWith {
                pm.getComponentEnabledSetting(it)
            }
            try {
                val icons = LauncherIcons(ctx)
                for (name in aliases.values) {
                    setState(name, COMPONENT_ENABLED_STATE_DEFAULT)
                }
                assertSelection(LauncherIcon.Glass)
                val next = LauncherIcon.FlatLight
                setState(
                    aliases.getValue(next),
                    COMPONENT_ENABLED_STATE_ENABLED
                )
                assertEquals(next, icons.selected())
                val order = LauncherIcon.entries.drop(1) +
                    LauncherIcon.Glass
                for (icon in order) {
                    icons.select(icon)
                    assertSelection(icon)
                    icons.select(icon)
                    assertSelection(icon)
                }
            } finally {
                for ((name, state) in saved) setState(name, state)
            }
        }
    }

    private fun assertSelection(icon: LauncherIcon) {
        val alias = aliases.getValue(icon)
        assertEquals(icon, LauncherIcons(ctx).selected())
        val query = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(ctx.packageName)
        val names = pm.queryIntentActivities(query, 0).map { res ->
            res.activityInfo.name
        }
        val known = aliases.values.map { it.className }
        assertEquals(
            listOf(alias.className),
            names.filter { it in known }
        )
        assertTrue(names.any { it.endsWith(".GalleryActivity") })
        val entry = pm.getLaunchIntentForPackage(ctx.packageName)
        assertEquals(main, entry?.component)
        val res = pm.resolveActivity(Intent().setComponent(main), 0)
        assertEquals(main.className, res?.activityInfo?.name)
        val info = pm.getActivityInfo(alias, 0)
        assertEquals(main.className, info.targetActivity)
        val ids = if (icon == LauncherIcon.Glass) {
            setOf(icon.icon, R.mipmap.ic_launcher_round)
        } else {
            setOf(icon.icon)
        }
        assertTrue(info.iconResource in ids)
        val img = info.loadIcon(pm)
        check(img is AdaptiveIconDrawable)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            assertNotNull(img.monochrome)
        }
    }

    private fun setState(name: ComponentName, state: Int) {
        pm.setComponentEnabledSetting(name, state, DONT_KILL_APP)
    }
}
