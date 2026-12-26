package io.github.shuretokki.sonnet.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = SonnetTheme.shapes.large
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(SonnetTheme.colors.card).outlined(shape)
            .padding(vertical = Dimens.spaceXs),
        content = content
    )
}

@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null
) {
    val colors = SonnetTheme.colors
    val text = SonnetTheme.text
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .pressFeedback()
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            null,
            Modifier.size(22.dp),
            colors.text
        )
        Text(title, Modifier.weight(1f), colors.text, style = text.body)
        if (note != null) {
            Text(
                note,
                Modifier.weight(1f),
                color = colors.textSoft,
                textAlign = TextAlign.End,
                style = text.note
            )
        }
        Icon(
            painterResource(R.drawable.ph_caret_right),
            null,
            Modifier.size(16.dp).scale(if (rtl) -1f else 1f, 1f),
            tint = colors.textSoft
        )
    }
}

@Composable
fun SegmentedChoice(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val colors = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    Column(modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
        Text(
            title,
            Modifier.semantics { heading() },
            color = colors.text,
            style = SonnetTheme.text.heading
        )
        Row(
            Modifier.fillMaxWidth().selectableGroup().clip(shape)
                .background(colors.card).outlined(shape)
                .padding(Dimens.spaceXs),
            content = content
        )
    }
}

@Composable
fun Segment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colors = SonnetTheme.colors
    val shape = SonnetTheme.shapes.small
    val base = modifier.heightIn(min = 48.dp).clip(shape)
    Box(
        (if (selected) base.background(colors.picked) else base)
            .selectable(
                selected,
                role = Role.RadioButton,
                onClick = {
                    if (!selected) {
                        haptic.performHapticFeedback(
                            HapticFeedbackType.SegmentTick
                        )
                    }
                    onClick()
                }
            )
            .padding(Dimens.spaceXs, Dimens.spaceSm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) colors.onPicked else colors.text,
            fontWeight = if (selected) FontWeight.SemiBold else null,
            textAlign = TextAlign.Center,
            style = SonnetTheme.text.label
        )
    }
}

@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, role = Role.Switch) { on ->
                val type = if (on) {
                    HapticFeedbackType.ToggleOn
                } else {
                    HapticFeedbackType.ToggleOff
                }
                haptic.performHapticFeedback(type)
                onChange(on)
            }.pressFeedback(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            Modifier.weight(1f),
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.body
        )
        Switch(checked, null)
    }
}
