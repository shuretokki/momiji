package io.github.shuretokki.sonnet.plugin

import android.util.Log
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.net.URL
import kotlin.time.measureTimedValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val TAG = "SonnetPlugin"
private const val INDEX =
    "https://raw.githubusercontent.com/LNReader/lnreader-plugins/" +
        "plugins/v3.0.0/.dist/plugins.min.json"

@Serializable
private data class Entry(val id: String, val url: String)

@RunWith(AndroidJUnit4::class)
class PluginRunnerTest {
    private val test = InstrumentationRegistry.getInstrumentation()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun run_realPlugins() = runBlocking {
        val ids =
            InstrumentationRegistry
                .getArguments()
                .getString("plugins", "royalroad")
                .split(",")
        val index =
            json.decodeFromString<List<Entry>>(download(INDEX))
        val agent =
            WebSettings.getDefaultUserAgent(test.targetContext)
        Log.i(TAG, "WebView ${version()}")
        val sandbox =
            PluginSandbox.connect(
                test.targetContext,
                PageLoader(agent, Dispatchers.IO)
            )
        val passed =
            sandbox.use {
                ids.count { id ->
                    val url = index.first { it.id == id }.url
                    runCatching { read(it, id, download(url)) }
                        .onFailure { e ->
                            Log.i(TAG, "$id FAIL $e")
                        }
                        .isSuccess
                }
            }
        assertTrue("No plugin finished", passed > 0)
    }

    private suspend fun read(
        sandbox: PluginSandbox,
        id: String,
        code: String
    ) {
        val (runner, loadTime) = measureTimedValue {
            sandbox.open(code)
        }
        runner.use {
            val (found, searchTime) =
                measureTimedValue {
                    it.run(PluginCall.Search("dragon", 1)).jsonArray
                }
            Log.i(TAG, "$id load $loadTime, ${found.size} results")
            val (novel, novelTime) =
                measureTimedValue {
                    it.run(PluginCall.Novel(path(found.first())))
                }
            val chapters =
                novel.jsonObject.getValue("chapters").jsonArray
            val (chapter, chapterTime) =
                measureTimedValue {
                    it.run(PluginCall.Chapter(path(chapters.first())))
                }
            val size = chapter.jsonPrimitive.content.length
            Log.i(
                TAG,
                "$id OK ${chapters.size} chapters, $size characters, " +
                    "search $searchTime, novel $novelTime, " +
                    "chapter $chapterTime"
            )
            assertTrue(size > 0)
        }
    }

    private fun path(item: JsonElement) = item.jsonObject
        .getValue("path")
        .jsonPrimitive.content

    private suspend fun download(url: String) =
        withContext(Dispatchers.IO) { URL(url).readText() }

    private fun version() =
        WebView.getCurrentWebViewPackage()?.versionName
}
