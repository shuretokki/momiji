package io.github.shuretokki.momiji.plugin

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
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val MAX_APPROVALS = 4
private const val TAG = "MomijiPlugin"
private const val INDEX =
    "https://raw.githubusercontent.com/LNReader/lnreader-plugins/" +
        "plugins/v3.0.0/.dist/plugins.min.json"

@Serializable
private data class Entry(
    val id: String,
    val url: String,
    val site: PluginSite
)

@RunWith(AndroidJUnit4::class)
class PluginRunnerTest {
    private val test = InstrumentationRegistry.getInstrumentation()
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun chapter_keepsInlineImagePages() = runBlocking {
        val img = "data:image/png;base64,AP8r"
        val js = """
            module.exports.default = {
                id: "pictures",
                popularNovels: () => [],
                searchNovels: () => [],
                parseNovel: () => ({}),
                parseChapter: () => ({ pages: ["$img", "/two.png"] })
            };
        """.trimIndent()
        val rules = HostRules(PluginSite("https://example.org"))
        val pages = PageLoader({ "Test" })
        PluginSandbox.connect(test.targetContext, pages).use {
            it.open(js, rules).use { src ->
                val urls = listOf(img, "https://example.org/two.png")
                assertEquals(
                    ChapterContent.Pictures(urls),
                    src.chapter(ChapterPath("/"))
                )
                assertArrayEquals(
                    byteArrayOf(0, -1, 43),
                    decodeInlinePicture(img)
                )
            }
        }
    }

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
        val _ = Log.i(TAG, "WebView ${version()}")
        val sandbox =
            PluginSandbox.connect(
                test.targetContext,
                PageLoader({ agent }, Dispatchers.IO)
            )
        val failed =
            sandbox.use {
                ids.filterNot { id ->
                    runCatching {
                        val entry = index.first { it.id == id }
                        readApproving(it, entry, download(entry.url))
                    }
                        .onFailure { e ->
                            val _ = Log.i(TAG, "$id FAIL $e")
                        }
                        .isSuccess
                }
            }
        assertEquals("Plugins failed", emptyList<String>(), failed)
    }

    private suspend fun readApproving(
        sandbox: PluginSandbox,
        entry: Entry,
        code: String
    ) {
        var rules = HostRules(entry.site)
        repeat(MAX_APPROVALS) {
            try {
                return read(sandbox, entry.id, code, rules)
            } catch (e: HostApprovalNeeded) {
                val _ = Log.i(TAG, "${entry.id} asks for ${e.hosts}")
                rules = rules.copy(allowed = rules.allowed + e.hosts)
            }
        }
        error("${entry.id} asked for hosts too often")
    }

    private suspend fun read(
        sandbox: PluginSandbox,
        id: String,
        code: String,
        rules: HostRules
    ) {
        val (src, loadTime) = measureTimedValue {
            sandbox.open(code, rules)
        }
        src.use {
            val (found, searchTime) =
                measureTimedValue {
                    it.search("dragon", page = 1)
                }
            val _ = Log.i(
                TAG,
                "$id load $loadTime, ${found.size} results"
            )
            val (novel, novelTime) =
                measureTimedValue {
                    it.novel(found.first().path)
                }
            val chapters = novel.chapters
            val (chapter, chapterTime) =
                measureTimedValue {
                    it.chapter(chapters.first().path)
                }
            val size = when (chapter) {
                is ChapterContent.Text -> chapter.html.length
                is ChapterContent.Pictures -> chapter.urls.size
            }
            val _ = Log.i(
                TAG,
                "$id OK ${chapters.size} chapters, size $size, " +
                    "search $searchTime, novel $novelTime, " +
                    "chapter $chapterTime"
            )
            assertTrue(size > 0)
        }
    }

    private suspend fun download(url: String) =
        withContext(Dispatchers.IO) { URL(url).readText() }

    private fun version() =
        WebView.getCurrentWebViewPackage()?.versionName
}
