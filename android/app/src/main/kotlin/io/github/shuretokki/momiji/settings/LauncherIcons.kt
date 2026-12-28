package io.github.shuretokki.momiji.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.ComponentEnabledSetting
import android.content.pm.PackageManager.DONT_KILL_APP
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.MainThread
import androidx.annotation.StringRes
import io.github.shuretokki.momiji.R

internal enum class LauncherIcon(
    val alias: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int
) {
    Glass(
        "LauncherGlass",
        R.string.launcher_glass,
        R.mipmap.ic_launcher
    ),
    FlatLight(
        "LauncherFlatLight",
        R.string.launcher_flat_light,
        R.mipmap.ic_launcher_flat_light
    ),
    FlatDark(
        "LauncherFlatDark",
        R.string.launcher_flat_dark,
        R.mipmap.ic_launcher_flat_dark
    ),
    Depth(
        "LauncherDepth",
        R.string.launcher_depth,
        R.mipmap.ic_launcher_depth
    )
}

internal class LauncherIcons(context: Context) {
    private val pm = context.packageManager
    private val aliases = LauncherIcon.entries.associateWith { icon ->
        ComponentName(
            context.packageName,
            "io.github.shuretokki.momiji.${icon.alias}"
        )
    }

    /**
     * Read Android's icon selection, with Glass on a fresh install.
     *
     * @return An enabled choice, or null if all aliases are off.
     */
    @MainThread
    fun selected(): LauncherIcon? = enabledIcons().firstOrNull()

    /**
     * Switch aliases without stopping this process.
     *
     * @param icon Launcher choice to enable.
     * @throws IllegalArgumentException If Android rejects an alias.
     * @throws SecurityException If Android refuses a component change.
     */
    @MainThread
    fun select(icon: LauncherIcon) {
        val on = enabledIcons()
        val off = (on - icon).map {
            aliases.getValue(it) to
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        val changes = if (icon in on) {
            off
        } else {
            // enable first so an interrupted switch leaves an alias on.
            val name = aliases.getValue(icon)
            listOf(name to COMPONENT_ENABLED_STATE_ENABLED) + off
        }
        if (changes.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val batch = changes.map { (name, state) ->
                ComponentEnabledSetting(name, state, DONT_KILL_APP)
            }
            pm.setComponentEnabledSettings(batch)
        } else {
            for ((name, state) in changes) {
                pm.setComponentEnabledSetting(
                    name,
                    state,
                    DONT_KILL_APP
                )
            }
        }
    }

    private fun enabledIcons(): List<LauncherIcon> {
        val states = aliases.mapValues { (_, name) ->
            pm.getComponentEnabledSetting(name)
        }
        val on = states.filterValues {
            it == COMPONENT_ENABLED_STATE_ENABLED
        }.keys
        val glass = LauncherIcon.Glass.takeIf {
            states[it] == COMPONENT_ENABLED_STATE_DEFAULT
        }
        return on.toList() + listOfNotNull(glass)
    }
}
