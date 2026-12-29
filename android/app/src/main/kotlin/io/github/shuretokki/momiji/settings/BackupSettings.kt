package io.github.shuretokki.momiji.settings

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.library.BackupTooLarge
import io.github.shuretokki.momiji.library.LibraryBackup
import io.github.shuretokki.momiji.library.NovelLibrary
import io.github.shuretokki.momiji.library.UnsupportedBackup
import io.github.shuretokki.momiji.library.encodeBackup
import io.github.shuretokki.momiji.library.importBackup
import io.github.shuretokki.momiji.library.readLibraryBackup
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val JSON_MIME = "application/json"
private val backupMimeTypes =
    arrayOf(JSON_MIME, "application/octet-stream", "text/*")

/**
 * Ask for confirmation before applying a backup from Android's picker.
 *
 * @param library Shelf to export or merge after confirmation.
 * @param notices Queue for transfer results.
 */
@Composable
internal fun BackupSettings(library: NovelLibrary, notices: Notices) {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val transfer = remember(files, library, notices, scope) {
        LibraryTransfer(files, library, notices, scope)
    }
    val create = rememberLauncherForActivityResult(
        CreateDocument(JSON_MIME)
    ) { uri -> if (uri != null) transfer.export(uri) }
    val open = rememberLauncherForActivityResult(OpenDocument()) {
        if (it != null) transfer.preview(it)
    }
    val idle = !transfer.working && transfer.pending == null
    LinkSetting(
        stringResource(R.string.library_export),
        if (idle) {
            { transfer.pick { create.launch("momiji-library.json") } }
        } else {
            null
        },
        R.drawable.solar_server
    )
    LinkSetting(
        stringResource(R.string.library_import),
        if (idle) {
            { transfer.pick { open.launch(backupMimeTypes) } }
        } else {
            null
        },
        R.drawable.solar_file_plus
    )
    if (transfer.pending != null) ImportConfirmation(transfer::answer)
}

@Composable
private fun ImportConfirmation(onAnswer: (Boolean) -> Unit) {
    MomijiDialog(
        DialogChoices(
            R.string.plugins_cancel,
            R.string.library_import_action
        ),
        onAnswer,
        onDismiss = { onAnswer(false) }
    ) {
        DialogText(
            stringResource(R.string.library_import_question),
            stringResource(R.string.library_import_note)
        )
    }
}

private class LibraryTransfer(
    private val files: ContentResolver,
    private val library: NovelLibrary,
    private val notices: Notices,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    var working by mutableStateOf(false)
        private set
    var pending by mutableStateOf<LibraryBackup?>(null)
        private set

    fun pick(open: () -> Unit) {
        try {
            open()
        } catch (_: ActivityNotFoundException) {
            fail(R.string.library_picker_failed)
        }
    }

    fun export(uri: Uri) = work(R.string.library_export_failed) {
        withContext(io) {
            val bytes = library.shelf.first().encodeBackup()
            if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
                throw FileNotFoundException()
            }
            val dst = files.openOutputStream(uri)
                ?: throw FileNotFoundException()
            dst.use { it.write(bytes) }
        }
        done(R.string.library_exported)
    }

    fun preview(uri: Uri) = work(
        R.string.library_open_failed,
        R.string.library_backup_invalid
    ) {
        pending = withContext(io) {
            if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
                throw FileNotFoundException()
            }
            val src = files.openInputStream(uri)
                ?: throw FileNotFoundException()
            readLibraryBackup(src)
        }
    }

    fun answer(yes: Boolean) {
        val doc = pending ?: return
        pending = null
        if (!yes) return
        work(R.string.library_import_failed) {
            library.importBackup(doc)
            done(R.string.library_imported)
        }
    }

    private fun work(
        @StringRes failure: Int,
        @StringRes malformed: Int = failure,
        operation: suspend () -> Unit
    ) {
        if (working) return
        working = true
        val _ = scope.launch {
            try {
                runTransfer(failure, malformed, operation)?.let(::fail)
            } finally {
                working = false
            }
        }
    }

    private suspend fun runTransfer(
        @StringRes failure: Int,
        @StringRes malformed: Int,
        operation: suspend () -> Unit
    ): Int? = try {
        operation()
        null
    } catch (err: IllegalArgumentException) {
        when (err) {
            is BackupTooLarge -> R.string.library_backup_too_large
            is UnsupportedBackup -> R.string.library_backup_unsupported
            else -> malformed
        }
    } catch (_: CharacterCodingException) {
        malformed
    } catch (_: IOException) {
        failure
    } catch (_: SecurityException) {
        failure
    }

    private fun fail(@StringRes text: Int) {
        notices.show(Notice(text, R.drawable.solar_close, News.Failed))
    }

    private fun done(@StringRes text: Int) {
        notices.show(Notice(text, R.drawable.solar_check))
    }
}
