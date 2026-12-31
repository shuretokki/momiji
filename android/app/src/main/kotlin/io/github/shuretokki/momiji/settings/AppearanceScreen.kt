package io.github.shuretokki.momiji.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.KindLabel
import io.github.shuretokki.momiji.appearance.Style
import io.github.shuretokki.momiji.appearance.textPercents
import io.github.shuretokki.momiji.design.ChoiceSetting
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.FontSetting
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MenuSetting
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.StepSetting
import io.github.shuretokki.momiji.design.Steps
import io.github.shuretokki.momiji.design.SubPage
import io.github.shuretokki.momiji.design.SwitchSetting

/**
 * Customize this app's look, launcher icon, and controls.
 *
 * Show extra surface options in dark mode, according to theme style.
 *
 * @param appearance App display preferences to show.
 * @param onChange Action that receives an edit to one preference.
 * @param onBack Action when a person taps Back.
 */
@Composable
fun AppearanceScreen(
    appearance: Appearance,
    onChange: ((Appearance) -> Appearance) -> Unit,
    onBack: () -> Unit
) = SubPage(stringResource(R.string.appearance), onBack) {
    SettingGroup(stringResource(R.string.look), afterTitle = true) {
        Look(appearance, onChange)
        ChoiceSetting(
            R.string.cover_quality,
            R.array.cover_qualities,
            appearance.coverQuality
        ) { picked -> onChange { it.copy(coverQuality = picked) } }
        LauncherIconSetting()
    }
    SettingGroup(stringResource(R.string.text_and_navigation)) {
        TextAndNavigation(appearance, onChange)
    }
    SettingGroup(stringResource(R.string.comfort)) {
        SwitchSetting(
            stringResource(R.string.less_motion),
            appearance.lessMotion,
            onChange = { on -> onChange { it.copy(lessMotion = on) } }
        )
        SwitchSetting(
            stringResource(R.string.vibration),
            appearance.vibration,
            onChange = { on -> onChange { it.copy(vibration = on) } }
        )
    }
}

private typealias Edit = ((Appearance) -> Appearance) -> Unit

@Composable
private fun Look(appearance: Appearance, onChange: Edit) {
    ChoiceSetting(
        R.string.appearance_mode,
        R.array.modes,
        appearance.mode
    ) { picked -> onChange { it.copy(mode = picked) } }
    ChoiceSetting(
        R.string.appearance_style,
        R.array.styles,
        appearance.style
    ) { picked -> onChange { it.copy(style = picked) } }
    ChoiceSetting(
        R.string.appearance_corners,
        R.array.corners,
        appearance.corners
    ) { picked -> onChange { it.copy(corners = picked) } }
    SchemeSetting(appearance) { picked ->
        onChange { it.copy(scheme = picked) }
    }
    val dark = MomijiTheme.colors.dark
    val soft = appearance.style == Style.Soft
    FoldRow(Unit.takeIf { dark && !soft }) {
        SwitchSetting(
            stringResource(R.string.highlight_surfaces),
            !appearance.flat,
            onChange = { on -> onChange { it.copy(flat = !on) } }
        )
    }
    FoldRow(Unit.takeIf { dark && soft }) {
        SwitchSetting(
            stringResource(R.string.black_background),
            appearance.black,
            onChange = { on -> onChange { it.copy(black = on) } }
        )
    }
}

private const val TEXT_SCALE_STEP = 5

@Composable
private fun TextAndNavigation(appearance: Appearance, onChange: Edit) {
    FontSetting(appearance.typeface, forInterface = true) { picked ->
        onChange { it.copy(font = picked) }
    }
    StepSetting(
        stringResource(R.string.text_size),
        Steps(
            appearance.textPercent,
            textPercents,
            TEXT_SCALE_STEP
        ) { "$it%" }
    ) { size -> onChange { it.copy(textPercent = size) } }
    SwitchSetting(
        stringResource(R.string.continue_in_navigation),
        appearance.continueInNavigation,
        onChange = { on ->
            onChange { it.copy(continueInNavigation = on) }
        }
    )
    ChoiceSetting(
        R.string.start_page,
        R.array.start_pages,
        appearance.start
    ) { picked -> onChange { it.copy(start = picked) } }
    ChoiceSetting(
        R.string.home_top,
        R.array.home_tops,
        appearance.homeTop
    ) { picked -> onChange { it.copy(homeTop = picked) } }
    KindLabelSetting(appearance.kindLabel) { kind ->
        onChange { it.copy(kindLabel = kind) }
    }
}

@Composable
private fun KindLabelSetting(
    picked: KindLabel,
    onPick: (KindLabel) -> Unit
) {
    val names = stringArrayResource(R.array.kind_labels)
    val haptic = LocalHapticFeedback.current
    MenuSetting(
        stringResource(R.string.kind_label),
        names[picked.ordinal],
        pickedBelowLabel = true
    ) { close ->
        MenuRows(KindLabel.entries) { kind ->
            MenuRow(
                names[kind.ordinal],
                onClick = {
                    close()
                    if (kind != picked) {
                        haptic.performHapticFeedback(
                            HapticFeedbackType.SegmentTick
                        )
                        onPick(kind)
                    }
                },
                selected = kind == picked
            )
        }
    }
}
