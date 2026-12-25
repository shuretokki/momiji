package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Typeface
import io.github.shuretokki.sonnet.shared.Dimens

private val CARD_HEIGHT = 76.dp
private val SAMPLE_HEIGHT = 36.dp

/**
 * Show fonts side by side, each written in its own letters.
 *
 * @param selected Font in use.
 * @param forInterface Whether to leave out fonts made for long texts.
 * @param modifier Modifier for this group.
 * @param onSelect Receives a tapped font.
 */
@Composable
internal fun FontChoices(
    selected: Typeface,
    forInterface: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (Typeface) -> Unit
) = Column(modifier, Arrangement.spacedBy(Dimens.spaceSm)) {
    val fonts = remember(forInterface) {
        Typeface.entries.filter { it.forInterface || !forInterface }
    }
    Text(
        stringResource(R.string.font),
        Modifier.semantics { heading() },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.heading
    )
    LazyRow(
        Modifier.selectableGroup(),
        rememberLazyListState(maxOf(0, fonts.indexOf(selected) - 1)),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        items(fonts) { font ->
            FontCard(font, font == selected) { onSelect(font) }
        }
    }
}

@Composable
private fun FontCard(
    font: Typeface,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = SonnetTheme.colors
    val shape = SonnetTheme.shapes.medium
    val family = rememberFontFamily(font)
    val ink = if (selected) c.onHero else c.text
    val fill = Modifier.background(c.card).outlined(shape)
    Column(
        modifier.widthIn(min = 88.dp).height(CARD_HEIGHT).clip(shape)
            .then(if (selected) Modifier.background(c.hero) else fill)
            .selectable(
                selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        Text(
            "Aa",
            Modifier.height(SAMPLE_HEIGHT)
                .wrapContentHeight(unbounded = true)
                .clearAndSetSemantics { },
            color = ink,
            fontFamily = family,
            style = SonnetTheme.text.title
        )
        Text(
            font.displayName(),
            color = ink,
            maxLines = 1,
            style = SonnetTheme.text.label
        )
    }
}

@Composable
@ReadOnlyComposable
private fun Typeface.displayName() = label ?: stringResource(
    if (this == Typeface.Serif) {
        R.string.font_system_serif
    } else {
        R.string.font_system
    }
)
