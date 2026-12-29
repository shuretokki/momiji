package io.github.shuretokki.momiji.settings

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.design.SettingNote
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.design.SwitchSetting
import io.github.shuretokki.momiji.library.BackupPlugins
import io.github.shuretokki.momiji.library.BackupTooLarge
import io.github.shuretokki.momiji.library.LibraryBackup
import io.github.shuretokki.momiji.library.NovelLibrary
import io.github.shuretokki.momiji.library.PluginRestoreFailures
import io.github.shuretokki.momiji.library.PluginRestorePlan
import io.github.shuretokki.momiji.library.UnsupportedBackup
import io.github.shuretokki.momiji.library.encodeBackup
import io.github.shuretokki.momiji.library.importBackup
import io.github.shuretokki.momiji.library.readLibraryBackup
import io.github.shuretokki.momiji.library.restoreBackup
import io.github.shuretokki.momiji.plugin.PluginLibrary
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.shared.Dimens
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

private const val JSON_MIME = "application/json"
private val backupMimeTypes =
    arrayOf(JSON_MIME, "application/octet-stream", "text/*")

/**
 * Ask for confirmation before applying a backup from Android's picker.
 *
 * @param library Shelf to export or merge after confirmation.
 * @param plugins Library that supplies plugin identities and installs
 *     plugins after confirmation.
 * @param notices Queue for transfer results.
 */
@Composable
internal fun BackupSettings(
    library: NovelLibrary,
    plugins: PluginLibrary,
    notices: Notices
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val transfer = remember(ctx, library, plugins, notices, scope) {
        LibraryTransfer(ctx, library, plugins, notices, scope)
    }
    val create = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(JSON_MIME)
    ) { uri -> if (uri != null) transfer.export(uri) }
    val open = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) {
        if (it != null) transfer.preview(it)
    }
    val idle = !transfer.working && transfer.pending == null &&
        transfer.followUp == null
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
    ImportStatus(transfer)
}

@Composable
private fun ImportStatus(transfer: LibraryTransfer) {
    transfer.pending?.let {
        ImportConfirmation(
            it.plan,
            it.backup.settings is JsonObject
        ) { yes, apply -> transfer.answer(yes, apply) }
    }
    transfer.followUp?.let {
        ImportFollowUp(it, transfer::dismissFollowUp)
    }
    if (transfer.restoring) {
        val text = stringResource(R.string.library_import_restoring)
        SettingNote(text)
        SpokenStatus(text)
    }
}

@Composable
private fun ImportConfirmation(
    plan: PluginRestorePlan,
    hasSettings: Boolean,
    onAnswer: (Boolean, Boolean) -> Unit
) {
    var replace by remember { mutableStateOf(false) }
    MomijiDialog(
        DialogChoices(
            R.string.plugins_cancel,
            R.string.library_import_action
        ),
        { onAnswer(it, replace) },
        onDismiss = { onAnswer(false, false) }
    ) {
        DialogText(
            stringResource(R.string.library_import_question),
            importPreviewText(plan)
        )
        if (hasSettings) {
            SwitchSetting(
                stringResource(R.string.library_replace_settings),
                replace,
                { replace = it },
                line = false
            )
            SettingNote(stringResource(R.string.library_settings_note))
        }
    }
}

@Composable
@ReadOnlyComposable
private fun importPreviewText(plan: PluginRestorePlan) = listOfNotNull(
    stringResource(R.string.library_import_note),
    backupSection(
        R.string.library_import_lists,
        plan.lists.joinToString("\n")
    ),
    backupSection(
        R.string.library_import_plugins,
        plan.remote.map { pluginLabel(it) }.joinToString("\n")
    ),
    backupSection(
        R.string.library_import_files,
        plan.files.joinToString("\n") { it.id }
    )
).joinToString("\n\n")

@Composable
private fun ImportFollowUp(
    followUp: BackupFollowUp,
    onClose: () -> Unit
) {
    val note = followUpText(followUp)
    MomijiSheet(onClose) { end ->
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(Dimens.spaceLg)
        ) {
            DialogText(stringResource(R.string.library_imported), note)
            MomijiButton(
                stringResource(R.string.library_import_done),
                { end {} },
                Modifier.fillMaxWidth().padding(top = Dimens.spaceSm)
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun followUpText(followUp: BackupFollowUp): String {
    val errs = followUp.failures
    return listOfNotNull(
        if (followUp.settingsFailed) {
            stringResource(R.string.library_import_settings_failed)
        } else {
            null
        },
        backupSection(
            R.string.library_import_failed_lists,
            errs.lists.joinToString("\n")
        ),
        backupSection(
            R.string.library_import_failed_plugins,
            errs.plugins.map { pluginLabel(it) }.joinToString("\n")
        ),
        if (errs.hasFailures) {
            stringResource(R.string.library_import_try_plugins)
        } else {
            null
        },
        backupSection(
            R.string.library_import_files,
            followUp.files.joinToString("\n") { it.id }
        )
    ).joinToString("\n\n")
}

@Composable
@ReadOnlyComposable
private fun pluginLabel(key: SourceKey) = stringResource(
    R.string.library_import_plugin_identity,
    key.id,
    key.listUrl
)

@Composable
@ReadOnlyComposable
private fun backupSection(@StringRes title: Int, entries: String) =
    if (entries.isEmpty()) {
        null
    } else {
        stringResource(title) + "\n" + entries
    }

private data class BackupPreview(
    val backup: LibraryBackup,
    val plan: PluginRestorePlan
)

private data class BackupFollowUp(
    val failures: PluginRestoreFailures,
    val files: List<SourceKey>,
    val settingsFailed: Boolean
)

private class LibraryTransfer(
    private val ctx: Context,
    private val library: NovelLibrary,
    private val plugins: PluginLibrary,
    private val notices: Notices,
    private val scope: CoroutineScope
) {
    var working by mutableStateOf(false)
        private set
    var pending by mutableStateOf<BackupPreview?>(null)
        private set
    var restoring by mutableStateOf(false)
        private set
    var followUp by mutableStateOf<BackupFollowUp?>(null)
        private set

    fun pick(open: () -> Unit) {
        try {
            open()
        } catch (_: ActivityNotFoundException) {
            fail(R.string.library_picker_failed)
        }
    }

    fun export(uri: Uri, io: CoroutineDispatcher = Dispatchers.IO) =
        work(R.string.library_export_failed) {
            val icon = LauncherIcons(ctx).selected()
            withContext(io) {
                val meta = BackupPlugins(plugins.snapshots.first())
                val shelf = library.shelf.first()
                val prefs = ctx.backupPreferences(shelf.checks, icon)
                val bytes = shelf.encodeBackup(meta, prefs)
                if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
                    throw FileNotFoundException()
                }
                val dst = ctx.contentResolver.openOutputStream(uri)
                    ?: throw FileNotFoundException()
                dst.use { it.write(bytes) }
            }
            done(R.string.library_exported)
        }

    fun preview(uri: Uri, io: CoroutineDispatcher = Dispatchers.IO) =
        work(
            R.string.library_open_failed,
            R.string.library_backup_invalid
        ) {
            pending = withContext(io) {
                if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
                    throw FileNotFoundException()
                }
                val src = ctx.contentResolver.openInputStream(uri)
                    ?: throw FileNotFoundException()
                val doc = readLibraryBackup(src)
                val plan = doc.plugins.planRestore(
                    plugins.snapshots.first()
                )
                BackupPreview(doc, plan)
            }
        }

    fun answer(
        yes: Boolean,
        replace: Boolean,
        io: CoroutineDispatcher = Dispatchers.IO
    ) {
        val preview = pending ?: return
        pending = null
        if (!yes) return
        work(R.string.library_import_failed) {
            val prefs = BackupPreferences.fromImport(
                preview.backup.settings,
                replace
            )
            library.importBackup(preview.backup, prefs?.checks)
            val saved = prefs == null || ctx.restorePreferences(prefs)
            restoring = true
            try {
                val errs = withContext(io) {
                    plugins.restoreBackup(preview.plan)
                }
                val local = preview.plan.files
                if (errs.hasFailures || local.isNotEmpty() || !saved) {
                    followUp = BackupFollowUp(errs, local, !saved)
                } else {
                    done(R.string.library_imported)
                }
            } finally {
                restoring = false
            }
        }
    }

    fun dismissFollowUp() {
        followUp = null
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
