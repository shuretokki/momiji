package io.github.shuretokki.sonnet.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.shared.Dimens

/** Show how picked colors, corners and letters look together. */
@Composable
internal fun LookSample(modifier: Modifier = Modifier) {
    val c = SonnetTheme.colors
    val shapes = SonnetTheme.shapes
    Row(
        modifier.fillMaxWidth().background(c.card, shapes.large)
            .outlined(shapes.large).padding(12.dp)
            .clearAndSetSemantics { },
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(52.dp, 74.dp)
                .background(c.hero, shapes.medium),
            Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ph_book_open),
                null,
                Modifier.size(22.dp),
                c.onHero
            )
        }
        SampleText()
    }
}

@Composable
private fun SampleText() = Column {
    val c = SonnetTheme.colors
    Text(
        stringResource(R.string.sample_novel),
        color = c.text,
        style = SonnetTheme.text.heading
    )
    Text(
        stringResource(R.string.chapter_number, "3"),
        color = c.textSoft,
        style = SonnetTheme.text.note
    )
    Text(
        stringResource(R.string.resume),
        Modifier.padding(top = Dimens.spaceSm)
            .background(c.action, SonnetTheme.shapes.small)
            .padding(12.dp, 5.dp),
        color = if (c.dark) Color.Black else Color.White,
        style = SonnetTheme.text.label
    )
}
