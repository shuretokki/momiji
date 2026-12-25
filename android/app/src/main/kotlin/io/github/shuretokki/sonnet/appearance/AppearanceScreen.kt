package io.github.shuretokki.sonnet.appearance

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.FontChoices
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.Segment
import io.github.shuretokki.sonnet.design.SegmentedChoice
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.enums.enumEntries

@Composable
fun AppearanceScreen(
    appearance: Appearance,
    onChange: ((Appearance) -> Appearance) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxSize().safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceMd)
) {
    PageHeader(stringResource(R.string.appearance)) {
        SonnetIconButton(
            R.drawable.ph_arrow_left,
            stringResource(R.string.back),
            onBack,
            mirrorInRtl = true
        )
    }
    AppearanceOptions(appearance, onChange)
}

@Composable
private fun AppearanceOptions(
    appearance: Appearance,
    onChange: ((Appearance) -> Appearance) -> Unit
) {
    Choices(R.string.appearance_mode, R.array.modes, appearance.mode) {
        onChange { prefs -> prefs.copy(mode = it) }
    }
    Choices(
        R.string.appearance_style,
        R.array.styles,
        appearance.style
    ) {
        onChange { prefs -> prefs.copy(style = it) }
    }
    FontChoices(appearance.typeface, forInterface = true) {
        onChange { prefs -> prefs.copy(font = it) }
    }
    Choices(
        R.string.appearance_corners,
        R.array.corners,
        appearance.corners
    ) {
        onChange { prefs -> prefs.copy(corners = it) }
    }
    Choices(
        R.string.appearance_navigation,
        R.array.navigation_styles,
        appearance.navigation
    ) {
        onChange { prefs -> prefs.copy(navigation = it) }
    }
    SchemeChoices(appearance) {
        onChange { prefs -> prefs.copy(scheme = it) }
    }
    if (appearance.style == Style.Soft) {
        BlackBackgroundSwitch(appearance.black) {
            onChange { prefs -> prefs.copy(black = it) }
        }
    }
}

@Composable
private fun BlackBackgroundSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val shape = SonnetTheme.shapes.large
    ListItem(
        modifier = Modifier.clip(shape).outlined(shape).toggleable(
            checked,
            role = Role.Switch,
            onValueChange = onChange
        ),
        trailingContent = { Switch(checked, null) }
    ) { Text(stringResource(R.string.black_background)) }
}

@Composable
private inline fun <reified T : Enum<T>> Choices(
    @StringRes title: Int,
    @ArrayRes labels: Int,
    selected: T,
    crossinline onSelect: (T) -> Unit
) {
    val names = stringArrayResource(labels)
    SegmentedChoice(stringResource(title)) {
        enumEntries<T>().forEach { entry ->
            Segment(
                names[entry.ordinal],
                entry == selected,
                { onSelect(entry) },
                Modifier.weight(1f)
            )
        }
    }
}
