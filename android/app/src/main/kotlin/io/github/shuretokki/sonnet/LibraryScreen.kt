package io.github.shuretokki.sonnet

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.MainPage

@Composable
fun LibraryScreen(
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) = MainPage(R.string.library, modifier, bottomPadding) {
    EmptyNotice(
        R.drawable.ph_books,
        stringResource(R.string.library_empty),
        stringResource(R.string.library_empty_note),
        action = {
            Button(onClick = onBrowse) {
                Text(stringResource(R.string.browse_novels))
            }
        }
    )
}
