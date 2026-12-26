package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.shuretokki.sonnet.design.Hold
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.RowPress
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.focusRing
import io.github.shuretokki.sonnet.design.pickQuiet
import io.github.shuretokki.sonnet.design.pickRow
import io.github.shuretokki.sonnet.design.pressArea
import io.github.shuretokki.sonnet.design.pressPage
import io.github.shuretokki.sonnet.design.pressQuiet
import io.github.shuretokki.sonnet.shared.Dimens

internal val pressSamples = listOf(
    Sample(
        "pressRow",
        "Use PressRow for a custom row in a list or card."
    ) {
        var holds by remember { mutableIntStateOf(0) }
        val gap = Arrangement.spacedBy(Dimens.spaceXs)
        Column(verticalArrangement = gap) {
            PressSample("Tap")
            PressSample(
                "Tap or hold ($holds holds)",
                press = RowPress(hold = Hold("Count hold") { holds++ })
            )
        }
    },
    Sample(
        "pressQuiet",
        "A tile with its own picture. It has no highlight."
    ) {
        TapRow("Tap") { Modifier.pressQuiet(onClick = it) }
    },
    Sample("pressPage", "A whole page that reacts to a tap.") {
        TapRow("Tap") { Modifier.pressPage("Count tap", it) }
    },
    Sample(
        "pressArea",
        "A small shape that still needs 48 dp for a finger."
    ) {
        TapRow("Tap") {
            Modifier.pressArea(
                SonnetTheme.shapes.small,
                PaddingValues(Dimens.spaceXs),
                onClick = it
            )
        }
    },
    Sample("pickRow", "One of several choices, as wide as its row.") {
        PickRow { on, tap ->
            Modifier.pickRow(on, Role.Checkbox, tap)
        }
    },
    Sample(
        "pickQuiet",
        "One of several small choices, such as a color dot."
    ) {
        PickRow { on, tap ->
            Modifier.pickQuiet(on, Role.Checkbox, onClick = tap)
        }
    },
    Sample(
        "focusRing",
        "Any control of yours that a keyboard can reach."
    ) {
        PressSample("Tab to focus or tap", Modifier.focusRing())
    }
)

@Composable
private fun PressSample(
    name: String,
    modifier: Modifier = Modifier,
    press: RowPress = RowPress()
) {
    var taps by remember { mutableIntStateOf(0) }
    PressRow({ taps++ }, modifier, PressRowLayout.Bare, press) {
        PressLabel("$name · $taps taps")
    }
}

@Composable
private fun TapRow(
    name: String,
    press: @Composable (() -> Unit) -> Modifier
) {
    var taps by remember { mutableIntStateOf(0) }
    PressLabel("$name · $taps taps", press { taps++ })
}

@Composable
private fun PickRow(
    pick: @Composable (Boolean, () -> Unit) -> Modifier
) {
    var on by remember { mutableStateOf(false) }
    val label = if (on) "Picked" else "Pick this row"
    PressLabel(label, pick(on) { on = !on })
}

@Composable
private fun PressLabel(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier.fillMaxWidth().heightIn(min = RowSize.touch)
            .background(SonnetTheme.colors.card)
            .padding(Dimens.spaceSm),
        color = SonnetTheme.colors.text
    )
