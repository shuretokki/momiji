package io.github.shuretokki.momiji.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import io.github.shuretokki.momiji.BuildConfig
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.NoticeAction
import io.github.shuretokki.momiji.design.Notices
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** Share only downloaded APKs through temporary Android read grants. */
class UpdateProvider : FileProvider()

internal sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data class Offer(val update: Update) : UpdateState

    class Downloading(val cancel: () -> Unit) : UpdateState

    data class Ready(val file: File, val version: String) : UpdateState
}

private const val LAST_CHECK = "lastCheck"
private val day = TimeUnit.DAYS.toMillis(1)

/**
 * Allow a manual check at any time and recover from clock changes.
 *
 * @param manual True for a tap in About.
 * @param now Current time in milliseconds.
 * @param last Previous attempt in milliseconds or zero.
 * @return Whether to contact GitHub.
 */
internal fun checkDue(manual: Boolean, now: Long, last: Long): Boolean =
    manual || last <= 0 || last > now || now - last >= day

/** Keep one update in flight across page changes and activity restarts. */
internal class AppUpdates(
    private val app: Context,
    private val http: OkHttpClient,
    private val notices: Notices,
    io: CoroutineDispatcher = Dispatchers.IO
) {
    private val scope = CoroutineScope(SupervisorJob() + io)
    private val current =
        MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state = current.asStateFlow()

    /**
     * Check for a matching APK without downloading it.
     *
     * @param manual Whether to bypass daily limits and show failures.
     */
    fun check(manual: Boolean) {
        if (!current.compareAndSet(
                UpdateState.Idle,
                UpdateState.Checking
            )
        ) {
            return
        }
        val _ = scope.launch {
            val next = attempt(manual, R.string.update_check_failed) {
                findUpdate(manual)
            }
            current.value = next ?: UpdateState.Idle
        }
    }

    private fun findUpdate(manual: Boolean): UpdateState.Offer? {
        val prefs =
            app.getSharedPreferences("updates", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(LAST_CHECK, 0)
        if (!checkDue(manual, now, last)) return null
        prefs.edit { val _ = putLong(LAST_CHECK, now) }
        val update = selectUpdate(
            http.latestRelease(),
            BuildConfig.VERSION_CODE,
            offline = BuildConfig.BUILD_TYPE == "offline"
        )
        if (update == null && manual) {
            notices.show(
                Notice(R.string.update_current, R.drawable.solar_check)
            )
        }
        return update?.let { UpdateState.Offer(it) }
    }

    /**
     * Respond only to a prompt that is still on screen.
     *
     * @param prompt Offer or verified package shown to a reader.
     * @param accept True for download or installation.
     * @param context Current activity context for Android's installer.
     */
    fun answer(prompt: UpdateState, accept: Boolean, context: Context) {
        if (!current.compareAndSet(prompt, UpdateState.Idle)) return
        if (!accept) {
            if (prompt is UpdateState.Ready) {
                val _ = scope.launch { val _ = prompt.file.delete() }
            }
            return
        }
        when (prompt) {
            is UpdateState.Offer -> download(prompt.update)

            is UpdateState.Ready -> install(prompt, context)

            UpdateState.Checking,
            is UpdateState.Downloading,
            UpdateState.Idle -> Unit
        }
    }

    private fun download(update: Update) {
        val call = http.updateCall(update)
        val pending = UpdateState.Downloading(call::cancel)
        current.value = pending
        val _ = scope.launch {
            val dir = app.cacheDir.resolve("updates")
            val file = dir.resolve("${System.nanoTime()}.apk")
            val ready =
                attempt(false, R.string.update_download_failed) {
                    val _ = file.parentFile?.mkdirs()
                    call.download(update, file)
                    verifyPackage(file, update)
                    UpdateState.Ready(file, update.version)
                }
            if (ready == null || call.isCanceled()) {
                val _ = file.delete()
                if (!call.isCanceled()) {
                    failed(R.string.update_download_failed)
                }
                current.value = UpdateState.Idle
            } else {
                current.value = ready
            }
        }
        notices.show(
            Notice(
                R.string.update_downloading,
                R.drawable.solar_alt_arrow_down,
                action = NoticeAction(R.string.plugins_cancel) {
                    pending.cancel()
                }
            )
        )
    }

    private fun verifyPackage(file: File, update: Update) {
        val info = requireNotNull(
            app.packageManager.getPackageArchiveInfo(file.path, 0)
        )
        require(info.packageName == app.packageName)
        require(info.versionName == update.version)
        require(
            PackageInfoCompat.getLongVersionCode(info) == update.code
        )
    }

    private fun install(prompt: UpdateState.Ready, context: Context) {
        val _ = attempt(true, R.string.update_install_failed) {
            require(prompt.file.isFile)
            if (app.packageManager.canRequestPackageInstalls()) {
                val uri = FileProvider.getUriForFile(
                    app,
                    "${app.packageName}.updates",
                    prompt.file
                )
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(
                            uri,
                            "application/vnd.android.package-archive"
                        )
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                )
            } else {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        "package:${app.packageName}".toUri()
                    )
                )
                current.value = prompt
            }
        }
    }

    private inline fun <T> attempt(
        report: Boolean,
        message: Int,
        work: () -> T
    ): T? {
        try {
            return work()
        } catch (_: IOException) {
            // includes network and cache failures
        } catch (_: IllegalArgumentException) {
            // includes malformed metadata and mismatched downloads
        } catch (_: ActivityNotFoundException) {
            // some devices have no installer
        } catch (_: SecurityException) {
            // device policy can restrict installs
        }
        if (report) failed(message)
        return null
    }

    private fun failed(message: Int) {
        notices.show(
            Notice(message, R.drawable.solar_danger_circle, News.Failed)
        )
    }
}
