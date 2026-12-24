package io.github.shuretokki.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.reader.shared.Dimens

@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
    Scaffold(modifier.fillMaxSize()) { insets ->
        Box(Modifier.padding(insets).padding(Dimens.spaceMd)) {
            Text(
                stringResource(R.string.library_empty),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
