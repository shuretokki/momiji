package io.github.shuretokki.sonnet

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.MainPage

@Composable
fun BrowseScreen(
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) = MainPage(R.string.browse, modifier, bottomPadding) {
    EmptyNotice(
        R.drawable.ph_compass,
        stringResource(R.string.browse_empty),
        stringResource(R.string.browse_empty_note)
    )
}
