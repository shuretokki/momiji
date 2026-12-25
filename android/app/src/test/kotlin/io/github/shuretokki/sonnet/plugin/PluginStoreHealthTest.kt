package io.github.shuretokki.sonnet.plugin

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PluginStoreHealthTest {
    @get:Rule
    val directory = TemporaryFolder()

    @Test
    fun recordHealth_ordinaryUseKeepsKnownResult() = runBlocking {
        val known = listOf(
            HealthOutcome.Working,
            HealthOutcome.MissingCover
        )
        for (state in known) {
            val p = checkedPlugin(state)
            val db = MemoryPluginStore(
                PluginStore(installed = listOf(p))
            )
            db.recordHealth(
                p,
                HealthOutcome.Working,
                HealthStep.Chapter,
                fromUse = true
            )
            assertEquals(p.health, db.plugin.health)
        }
    }

    @Test
    fun recordHealth_goodLoadClearsProblemUpToItsStep() = runBlocking {
        val cases = listOf(
            HealthStep.Popular to HealthOutcome.Working,
            HealthStep.Chapter to HealthOutcome.Verification
        )
        for ((failed, want) in cases) {
            val p = checkedPlugin(HealthOutcome.Verification, failed)
            val db = MemoryPluginStore(
                PluginStore(installed = listOf(p))
            )
            db.recordHealth(
                p,
                HealthOutcome.Working,
                HealthStep.Popular,
                fromUse = true
            )
            assertEquals(want, db.plugin.health?.outcome)
        }
    }

    @Test
    fun recordHealth_manualCheckRefreshesTime() = runBlocking {
        val p = checkedPlugin(HealthOutcome.Working)
        val db = MemoryPluginStore(PluginStore(installed = listOf(p)))
        db.recordHealth(p, HealthOutcome.Working, HealthStep.Cover)
        val check = checkNotNull(db.plugin.health)
        assertEquals(HealthOutcome.Working, check.outcome)
        val old = checkNotNull(p.health)
        assertTrue(check.checkedAtMs > old.checkedAtMs)
    }

    @Test
    fun update_clearsHealthAndRejectsStaleChecks() = runBlocking {
        val url = "https://example.org/list.json"
        val db = MemoryPluginStore(PluginStore(lists = listOf(url)))
        val entry = ListedPlugin(
            "demo",
            "Demo",
            "https://example.org",
            "en",
            "1",
            "https://example.org/source.js",
            "https://example.org/icon.png"
        )
        var code = "demo v1"
        val lib = PluginLibrary({ code }, directory.root, db)
        val p = lib.install(url, entry)
        db.recordHealth(p, HealthOutcome.Working)
        assertEquals(HealthOutcome.Working, db.plugin.health?.outcome)
        code = "demo v2"
        val next = lib.update(url, entry.copy(version = "2")).plugin
        assertNull(db.plugin.lastCheck)
        db.recordHealth(p, HealthOutcome.Broken)
        assertNull(db.plugin.lastCheck)
        db.recordHealth(next, HealthOutcome.Working)
        val _ = lib.goBack(url, entry.id)
        assertEquals(p.current, db.plugin.current)
        assertNull(db.plugin.lastCheck)
    }

    private fun checkedPlugin(
        outcome: HealthOutcome,
        step: HealthStep = HealthStep.Cover
    ) = healthTestPlugin.copy(
        lastCheck = PluginCheck(
            healthTestPlugin.current,
            outcome,
            step,
            checkedAtMs = 0
        )
    )
}

internal val healthTestPlugin = InstalledPlugin(
    id = "demo",
    name = "Demo",
    site = "https://example.org",
    lang = "en",
    iconUrl = "https://example.org/icon.png",
    listUrl = "https://example.org/list.json",
    current = Revision("1", "demo"),
    hosts = HostRules("https://example.org")
)

internal class MemoryPluginStore(initial: PluginStore) :
    DataStore<PluginStore> {
    override val data = MutableStateFlow(initial)
    val plugin get() = data.value.installed.single()

    override suspend fun updateData(
        transform: suspend (PluginStore) -> PluginStore
    ): PluginStore = transform(data.value).also { data.value = it }
}
