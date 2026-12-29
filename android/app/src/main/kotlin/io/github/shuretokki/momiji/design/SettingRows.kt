package io.github.shuretokki.momiji.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

internal val SETTING_HEIGHT = RowSize.touch
private val LABEL_CARD_GAP = 10.dp
private val LINE_AFTER_ICON =
    Dimens.spaceMd + IconSize.medium + Dimens.spaceTile
private const val SWITCH_SCALE = 0.8f

/**
 * Hold related settings in a shared card under a small heading.
 *
 * @param title Group heading, or null to omit its label and spacing.
 * @param modifier Layout for this group and heading.
 * @param afterTitle Whether to omit space above this group heading.
 * @param content Setting rows in display order.
 */
@Composable
internal fun SettingGroup(
    title: String?,
    modifier: Modifier = Modifier,
    afterTitle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) = Column(modifier) {
    if (title != null) {
        Text(
            title,
            Modifier.padding(
                start = Dimens.spaceXs,
                top = if (afterTitle) 0.dp else PageSize.section,
                bottom = LABEL_CARD_GAP
            )
                .semantics { heading() },
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.label
        )
    }
    Column(
        Modifier.fillMaxWidth()
            .surface(MomijiTheme.shapes.large, MomijiTheme.colors.card)
    ) {
        // each row draws a line on top. this clips a first one away.
        Column(Modifier.offset(y = (-1).dp), content = content)
    }
}

/**
 * Show a setting name with a control that can wrap to another line.
 *
 * @param label Name of this setting.
 * @param modifier Layout and optional interactions for this row.
 * @param icon Drawable resource before this name, or null for no icon.
 * @param line Whether to separate this row with a divider above.
 * @param content Control that ends this row.
 */
@Composable
internal fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    line: Boolean = true,
    content: @Composable RowScope.() -> Unit = {}
) = SettingRowContent(
    label,
    modifier.lineOnTop(line, afterIcon = icon != null),
    icon,
    content = content
)

/**
 * Make a whole setting row pressable while keeping room for controls.
 *
 * @param label Name of this setting.
 * @param onClick Action for a press on this row.
 * @param icon Drawable resource before this name.
 * @param content Control or value that ends this row.
 */
@Composable
internal fun SettingRow(
    label: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    content: @Composable RowScope.() -> Unit = {}
) = SettingRow(label, Modifier.pressRow(onClick = onClick), icon) {
    content()
}

/**
 * Draw an inset divider along a row's top edge.
 *
 * @param shown If true, draw a divider.
 * @param afterIcon If true, start a divider after a leading icon.
 * @return If [shown] is true, return a modifier that draws a divider.
 *     Otherwise, return this modifier.
 */
@Composable
@ReadOnlyComposable
private fun Modifier.lineOnTop(
    shown: Boolean,
    afterIcon: Boolean
): Modifier {
    if (!shown) return this
    val line = MomijiTheme.colors.text.copy(alpha = Fade.FAINT)
    return drawBehind {
        val inset =
            (if (afterIcon) LINE_AFTER_ICON else Dimens.spaceMd).toPx()
        val ltr = layoutDirection == LayoutDirection.Ltr
        drawLine(
            line,
            Offset(if (ltr) inset else 0f, 0f),
            Offset(if (ltr) size.width else size.width - inset, 0f),
            LineSize.thin.toPx()
        )
    }
}

@Composable
private fun SettingRowContent(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    note: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val c = MomijiTheme.colors
    val gap = Dimens.spaceTile
    FlowRow(
        modifier.fillMaxWidth().heightIn(min = SETTING_HEIGHT)
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(gap, Alignment.End),
        Arrangement.Center,
        Alignment.CenterVertically
    ) {
        icon?.let {
            Icon(
                painterResource(it),
                null,
                Modifier.size(IconSize.medium),
                c.text
            )
        }
        Column(Modifier.weight(1f).padding(vertical = Dimens.spaceXs)) {
            Text(
                label,
                color = c.text,
                style = MomijiTheme.text.setting
            )
            if (note != null) {
                Text(
                    note,
                    color = c.textSoft,
                    style = MomijiTheme.text.note
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Show a setting's value in softer text on one line.
 *
 * @param text Value to display, with an ellipsis if too long.
 */
@Composable
internal fun SettingNote(text: String) = Text(
    text,
    color = MomijiTheme.colors.textSoft,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    style = MomijiTheme.text.note
)

/**
 * Open another page from a list of settings.
 *
 * @param label Visible name of this destination.
 * @param onClick Opens this destination, or null to dim and disable.
 * @param icon Drawable resource before this name, or null for no icon.
 * @param note Value beside this name, or null for no value text.
 */
@Composable
internal fun LinkSetting(
    label: String,
    onClick: (() -> Unit)?,
    @DrawableRes icon: Int? = null,
    note: String? = null
) = SettingRowContent(
    label,
    Modifier.clickable(
        enabled = onClick != null,
        role = Role.Button,
        onClick = onClick ?: {}
    ).lineOnTop(true, afterIcon = icon != null)
        .dimUnless(onClick != null),
    icon
) {
    note?.let { SettingNote(it) }
    Icon(
        painterResource(R.drawable.solar_alt_arrow_right),
        null,
        Modifier.size(IconSize.small).mirrorInRtl(),
        MomijiTheme.colors.textSoft
    )
}

/**
 * Toggle a setting with a press anywhere on its row.
 *
 * An enabled press requests vibration feedback for its new state.
 *
 * @param label Visible name of this setting.
 * @param checked Whether this setting is on.
 * @param onChange Receives a new state, or null to dim and disable.
 * @param modifier Layout for this row.
 * @param line Whether to draw a divider above this row.
 */
@Composable
internal fun SwitchSetting(
    label: String,
    checked: Boolean,
    onChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    line: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val mod = modifier.toggleable(
        checked,
        enabled = onChange != null,
        role = Role.Switch
    ) { on ->
        if (onChange == null) return@toggleable
        haptic.performHapticFeedback(
            if (on) {
                HapticFeedbackType.ToggleOn
            } else {
                HapticFeedbackType.ToggleOff
            }
        )
        onChange(on)
    }
    SettingRowContent(
        label,
        mod.lineOnTop(line, afterIcon = false)
            .dimUnless(onChange != null)
    ) {
        Switch(checked, null, Modifier.scale(SWITCH_SCALE))
    }
}

/**
 * Show a setting whose choices open in a menu.
 *
 * @param label Visible name of this setting.
 * @param picked Choice in use.
 * @param icon Drawable resource before this name, or null for no icon.
 * @param pickedBelowLabel If true, show this choice below its setting
 *     label and let this choice wrap.
 * @param content Menu rows that receive a function to close this menu.
 */
@Composable
internal fun MenuSetting(
    label: String,
    picked: String,
    @DrawableRes icon: Int? = null,
    pickedBelowLabel: Boolean = false,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) = AnchoredMenu({ open ->
    SettingRowContent(
        label,
        Modifier.clickable(role = Role.DropdownList, onClick = open)
            .lineOnTop(true, afterIcon = icon != null),
        icon,
        note = picked.takeIf { pickedBelowLabel }
    ) {
        if (!pickedBelowLabel) SettingNote(picked)
        Icon(
            painterResource(R.drawable.solar_chevrons_up_down),
            null,
            Modifier.size(IconSize.small),
            MomijiTheme.colors.textSoft
        )
    }
}, title = label, content = content)
