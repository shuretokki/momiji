package io.github.shuretokki.sonnet.probe

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.webkit.WebSettings
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import io.github.shuretokki.sonnet.plugin.PageLoader
import io.github.shuretokki.sonnet.plugin.PluginCall
import io.github.shuretokki.sonnet.plugin.PluginRunner
import io.github.shuretokki.sonnet.plugin.PluginSandbox
import java.net.URL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val INDEX =
    "https://raw.githubusercontent.com/LNReader/lnreader-plugins/" +
        "plugins/v3.0.0/.dist/plugins.min.json"
private const val PLUGIN = "readnovelfull"
private const val CHAPTERS = 100
private const val PAUSE_MS = 700L
private const val NOTICE_ID = 1

class DownloadWorker @JvmOverloads constructor(
    context: Context,
    parameters: WorkerParameters,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : CoroutineWorker(context, parameters) {
    @Serializable
    private data class Entry(val id: String, val url: String)

    override suspend fun doWork(): Result {
        setForeground(getForegroundInfo())
        val agent = WebSettings.getDefaultUserAgent(applicationContext)
        val pages = PageLoader(agent, io)
        val sandbox = PluginSandbox.connect(applicationContext, pages)
        sandbox.use { box -> box.open(findPlugin()).use { save(it) } }
        Log.i(PROBE_TAG, "download finished")
        return Result.success()
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notice = probeNotice(applicationContext)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return ForegroundInfo(NOTICE_ID, notice)
        }
        val type = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        return ForegroundInfo(NOTICE_ID, notice, type)
    }

    private suspend fun findPlugin(): String {
        val json = Json { ignoreUnknownKeys = true }
        val index = json.decodeFromString<List<Entry>>(read(INDEX))
        return read(index.first { it.id == PLUGIN }.url)
    }

    private suspend fun save(plugin: PluginRunner) {
        val found = plugin.run(PluginCall.Search("dragon", 1)).jsonArray
        val novel = plugin.run(PluginCall.Novel(path(found.first())))
        val chapters = novel.jsonObject.getValue("chapters").jsonArray
        val start = SystemClock.elapsedRealtime()
        chapters.take(CHAPTERS).forEachIndexed { i, chapter ->
            val text = plugin.run(PluginCall.Chapter(path(chapter)))
            applicationContext.openFileOutput("probe-$i", 0).use {
                it.write(text.jsonPrimitive.content.toByteArray())
            }
            val time = SystemClock.elapsedRealtime() - start
            Log.i(PROBE_TAG, "chapter $i saved at $time")
            delay(PAUSE_MS)
        }
    }

    private fun path(item: JsonElement) = item.jsonObject
        .getValue("path")
        .jsonPrimitive.content

    private suspend fun read(url: String) =
        withContext(io) { URL(url).readText() }
}
