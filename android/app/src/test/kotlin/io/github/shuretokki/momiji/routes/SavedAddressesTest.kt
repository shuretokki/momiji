package io.github.shuretokki.momiji.routes

import io.github.shuretokki.momiji.library.NovelShelfSerializer
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.PluginSite
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.pluginSerializer
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedAddressesTest {
    @Test
    fun novelsJson_preservesSavedPathsAndHistory() = runBlocking {
        val json = """
            {
              "novels": [{
                "key": {
                  "source": {"listUrl":"https://lists.example/list.json","id":"demo"},
                  "path": "/novels/one"
                },
                "name": "One", "sourceName": "Demo", "cover": null,
                "saved": true, "pinned": false,
                "place": {
                  "path": "https://demo.example/chapters/2", "name": "Two",
                  "listPage": 1, "item": 3, "offsetPx": 24, "sample": false
                },
                "readAtMs": 1728086400000, "readDays": [20000, 20001],
                "seenCount": null, "newCount": 0, "finished": ["/chapters/1"],
                "tracksFinished": true, "checkedAtMs": 0, "genres": [],
                "completed": false
              }],
              "checks": "Hourly"
            }
        """.trimIndent()
        val shelf =
            NovelShelfSerializer.readFrom(json.byteInputStream())
        val novel = shelf.history.single()
        assertEquals(NovelPath("/novels/one"), novel.key.path)
        assertEquals(TitleKind.Novel, novel.kind)
        assertNull(novel.saidKind)
        assertNull(novel.learnedKind)
        val at = checkNotNull(novel.place)
        assertEquals(
            ChapterPath("https://demo.example/chapters/2"),
            at.path
        )
        assertEquals(setOf(ChapterPath("/chapters/1")), novel.finished)
        assertEquals(listOf(20000L, 20001L), novel.readDays)
        assertEquals(3, at.item)

        val buf = ByteArrayOutputStream()
        NovelShelfSerializer.writeTo(shelf, buf)
        val saved = json.replace(
            "\"completed\": false",
            "\"completed\": false, \"saidKind\": null, \"learnedKind\": null"
        )
        assertEquals(
            Json.parseToJsonElement(saved),
            Json.parseToJsonElement(buf.toByteArray().decodeToString())
        )
    }

    @Test
    fun pluginsJson_preservesSavedSiteAndHostRules() = runBlocking {
        val json = """
            {
              "lists": ["https://lists.example/list.json"],
              "installed": [{
                "id": "demo", "name": "Demo", "site": "https://demo.example",
                "lang": "en", "iconUrl": "https://lists.example/demo.png",
                "listUrl": "https://lists.example/list.json",
                "current": {"version":"1","sha256":"demo"}, "previous": null,
                "hosts": {
                  "site": "https://demo.example", "allowed": ["images.example"],
                  "denied": ["ads.example"], "signedIn": true
                },
                "lastCheck": null, "settings": {}, "details": null
              }]
            }
        """.trimIndent()
        val store = pluginSerializer.readFrom(json.byteInputStream())
        val p = store.installed.single()
        val site = PluginSite("https://demo.example")
        assertEquals(site, p.site)
        assertEquals(site, p.hosts.site)
        assertEquals(setOf("images.example"), p.hosts.allowed)
        assertEquals(setOf("ads.example"), p.hosts.denied)

        val buf = ByteArrayOutputStream()
        pluginSerializer.writeTo(store, buf)
        assertEquals(
            Json.parseToJsonElement(json),
            Json.parseToJsonElement(buf.toByteArray().decodeToString())
        )
    }

    @Test
    fun sourcePage_preservesSavedRoute() {
        val json = """
            {
              "source": {"listUrl":"https://lists.example/list.json","id":"demo"},
              "name": "Demo", "term": "novel", "author": "Writer"
            }
        """.trimIndent()
        val page = Json.decodeFromString<SourcePage>(json)
        assertEquals("Writer", page.author)
        assertEquals(
            Json.parseToJsonElement(json),
            Json.parseToJsonElement(Json.encodeToString(page))
        )
    }

    @Test
    fun novelPage_preservesSavedRoute() {
        val json = """
            {
              "source": {"listUrl":"https://lists.example/list.json","id":"demo"},
              "path": "/novels/one", "name": "One", "cover": null
            }
        """.trimIndent()
        val page = Json.decodeFromString<NovelPage>(json)
        assertEquals(NovelPath("/novels/one"), page.path)
        assertEquals("One", page.name)
        assertEquals(
            Json.parseToJsonElement(json),
            Json.parseToJsonElement(Json.encodeToString(page))
        )
    }
}
