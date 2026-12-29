package io.github.shuretokki.momiji.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MenuSetting
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.shared.Dimens

/** Apply each pick immediately and show Android's selected icon. */
@Composable
internal fun LauncherIconSetting() {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val icons = remember(ctx) { LauncherIcons(ctx) }
    var picked by remember(icons) { mutableStateOf(icons.selected()) }
    var failed by remember(icons) { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        picked = icons.selected()
    }
    MenuSetting(
        stringResource(R.string.launcher_icon),
        stringResource(picked?.label ?: R.string.choose_launcher_icon)
    ) { close ->
        MenuRows(LauncherIcon.entries) { icon ->
            MenuRow(
                stringResource(icon.label),
                onClick = {
                    close()
                    failed = !trySelect(icons, icon)
                    val next = icons.selected()
                    if (!failed && next != picked) {
                        haptic.performHapticFeedback(
                            HapticFeedbackType.SegmentTick
                        )
                    }
                    picked = next
                },
                selected = picked == icon
            ) { LauncherIconPreview(icon) }
        }
    }
    if (failed) {
        val msg = stringResource(R.string.launcher_icon_failed)
        Column(Modifier.padding(Dimens.spaceMd)) {
            SettingNote(msg)
            SpokenStatus(msg)
        }
    }
}

private fun trySelect(
    icons: LauncherIcons,
    icon: LauncherIcon
): Boolean = try {
    icons.select(icon)
    true
} catch (_: IllegalArgumentException) {
    false
} catch (_: SecurityException) {
    false
}

@Composable
private fun LauncherIconPreview(icon: LauncherIcon) {
    val res = LocalResources.current
    val px = with(LocalDensity.current) {
        Dimens.spaceXl.roundToPx()
    }
    val image = remember(res, icon, px) {
        val drawable = ResourcesCompat.getDrawable(res, icon.icon, null)
        checkNotNull(drawable).toBitmap(px, px).asImageBitmap()
    }
    Image(image, null, Modifier.size(Dimens.spaceXl))
}
