package io.github.shuretokki.momiji.plugin

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PluginFileTest {
    @get:Rule
    val directory = TemporaryFolder()

    @Test
    fun backupRules_excludePluginSettingsInEachMode() {
        val dir = File("src/main/res/xml")
        val rule = """<exclude domain="file" """ +
            """path="datastore/plugins.json" />"""
        val old = dir.resolve("backup_rules.xml").readText()
        val rules = dir.resolve("data_extraction_rules.xml").readText()
        assertTrue(rule in old)
        for (mode in listOf("cloud-backup", "device-transfer")) {
            val body = rules.substringAfter("<$mode>", "")
                .substringBefore("</$mode>")
            assertTrue(rule in body)
        }
    }

    @Test
    fun addFile_replacesCodeAndKeepsSignIn() = runBlocking {
        val db = MemoryPluginStore(PluginStore())
        val lib = PluginLibrary({ error("No web") }, directory.root, db)
        val first = lib.addFile { file("one").byteInputStream() }
        assertEquals("one", lib.readCode(first.current))
        val _ = lib.edit(first.source) {
            it.copy(hosts = it.hosts.copy(signedIn = true))
        }
        val next = lib.addFile { file("two").byteInputStream() }
        assertEquals("two", lib.readCode(next.current))
        assertEquals(first.current, next.previous)
        assertTrue(db.plugin.hosts.signedIn)
    }

    @Test
    fun addFile_dropsSignInForAnotherSite() = runBlocking {
        val db = MemoryPluginStore(PluginStore())
        val wiped = mutableListOf<String>()
        val lib = PluginLibrary(
            { error("No web") },
            directory.root,
            db
        ) { wiped += it }
        val first = lib.addFile { file("one").byteInputStream() }
        val _ = lib.edit(first.source) {
            it.copy(hosts = it.hosts.copy(signedIn = true))
        }
        val other = file("one").replace("example.org", "example.com")
        val next = lib.addFile { other.byteInputStream() }
        val site = PluginSite("https://example.com")
        assertEquals(site, next.site)
        assertEquals(HostRules(site), next.hosts)
        assertEquals(next, db.plugin)
        assertEquals(listOf(first.source.profile), wiped)
    }

    @Test
    fun parsePluginFile_refusesOtherFiles() {
        val bad = listOf(
            "[]",
            "{}",
            file(""),
            file("x").replace("https://", "http://"),
            file("x").replace("\"Demo\"", "\" \"")
        )
        for (text in bad) {
            val _ = assertThrows(
                IllegalArgumentException::class.java
            ) { val _ = parsePluginFile(text) }
        }
    }

    private fun file(code: String) = """
        {"id": "demo", "name": "Demo", "lang": "English",
         "site": "https://example.org", "version": "1",
         "code": "$code", "extra": 1}
    """
}
