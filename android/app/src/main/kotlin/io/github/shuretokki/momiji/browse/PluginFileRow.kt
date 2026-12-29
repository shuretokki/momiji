package io.github.shuretokki.momiji.browse

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ActionRow
import io.github.shuretokki.momiji.design.cardRow
import java.io.FileNotFoundException
import java.io.InputStream

/**
 * Offer to add a plugin that a person keeps in a file.
 *
 * Canceling file selection leaves this row idle.
 *
 * @param modifier Layout for this row.
 * @param onFile Action that receives a way to open a selected file.
 *     Opening can fail if that file is unavailable.
 */
@Composable
internal fun PluginFileRow(
    modifier: Modifier = Modifier,
    onFile: (open: () -> InputStream) -> Unit
) {
    val files = LocalContext.current.contentResolver
    val picker = rememberLauncherForActivityResult(OpenDocument()) {
        val uri = it ?: return@rememberLauncherForActivityResult
        onFile {
            files.openInputStream(uri) ?: throw FileNotFoundException()
        }
    }
    ActionRow(
        R.drawable.solar_file_plus,
        stringResource(R.string.plugins_add_file),
        { picker.launch(fileTypes) },
        modifier.cardRow(first = true, last = true)
    )
}

// file apps disagree on a type for JSON.
private val fileTypes =
    arrayOf("application/json", "application/octet-stream", "text/*")
