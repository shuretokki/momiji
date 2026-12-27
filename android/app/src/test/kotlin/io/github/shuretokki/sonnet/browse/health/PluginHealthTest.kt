package io.github.shuretokki.sonnet.browse.health

import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.MemoryPluginStore
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.PluginDetails
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceBroken
import io.github.shuretokki.sonnet.plugin.healthTestPlugin
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PluginHealthTest {
    private val plugin = healthTestPlugin
    private val db = MemoryPluginStore(
        PluginStore(installed = listOf(plugin))
    )

    @Test
    fun check_keepsGoingAfterFailedStep() = runBlocking {
        val seen = mutableListOf<HealthStep>()
        val health = PluginHealth(db, { true }) { _, run ->
            val _ = run.step(HealthStep.Popular) {
                throw SourceBroken("Failed")
            }
            val _ = run.step(HealthStep.Search) { }
        }
        val _ = health.check(plugin) { seen += it }
        val res = checkNotNull(db.plugin.health).results
        assertEquals(
            listOf(HealthStep.Popular, HealthStep.Search),
            seen
        )
        assertEquals(HealthOutcome.Broken, res[HealthStep.Popular])
        assertEquals(HealthOutcome.Working, res[HealthStep.Search])
        assertEquals(HealthOutcome.Skipped, res[HealthStep.Chapter])
    }

    @Test
    fun check_opensNoChapterWhileSignedIn() = runBlocking {
        val own =
            plugin.copy(hosts = plugin.hosts.copy(signedIn = true))
        val db = MemoryPluginStore(PluginStore(installed = listOf(own)))
        val seen = mutableListOf<HealthStep>()
        val health = PluginHealth(db, { true }) { _, run ->
            val _ = run.step(HealthStep.Novel) { }
            val _ = run.step(HealthStep.Chapter) { error("Opened") }
        }
        val _ = health.check(own) { seen += it }
        val res = checkNotNull(db.plugin.health).results
        assertEquals(listOf(HealthStep.Novel), seen)
        assertEquals(HealthOutcome.Working, res[HealthStep.Novel])
        assertEquals(HealthOutcome.Skipped, res[HealthStep.Chapter])
    }

    @Test
    fun check_appliesFreshChapterPolicy() = runBlocking {
        for (on in listOf(false, true)) {
            val hosts = plugin.hosts.copy(signedIn = on)
            val own = plugin.copy(hosts = hosts)
            db.data.value = PluginStore(installed = listOf(own))
            val cases = listOf(false to true, true to !on, null to !on)
            for ((marks, allow) in cases) {
                val meta = marks?.let {
                    PluginDetails(openingMarksRead = it)
                }
                val probe = PluginHealth(db, { true }) { _, run ->
                    run.saveDetails(meta)
                    val _ = run.step(HealthStep.Chapter) { }
                }
                val _ = probe.check(own) {}
                assertEquals(meta, db.plugin.details)
                val steps = checkNotNull(db.plugin.health).results
                val step = steps[HealthStep.Chapter]
                assertEquals(allow, step == HealthOutcome.Working)
            }
        }
    }

    @Test
    fun step_mapsReportedFailures() = runBlocking {
        val url = plugin.site.text.toHttpUrl()
        val cases = listOf(
            ChallengeNeeded("Verify", url) {} to
                HealthOutcome.Verification,
            HostApprovalNeeded(emptySet()) to HealthOutcome.Permission,
            SiteFailed("Unavailable") to HealthOutcome.Unavailable,
            IOException() to HealthOutcome.Unavailable
        )
        for ((err, want) in cases) {
            val run = HealthRun { }
            assertNull(run.step<Unit>(HealthStep.Novel) { throw err })
            assertEquals(want, run.results[HealthStep.Novel])
        }
    }

    @Test
    fun searchTerm_picksLongestWord() {
        val link = NovelLink("Mother of Learning", NovelPath("/mol"))
        assertEquals("Learning", searchTerm(link))
        assertEquals("the", searchTerm(null))
    }

    @Test
    fun check_leavesHealthUntouchedWhenNetworkDrops() = runBlocking {
        var online = true
        val probe = PluginHealth(db, { online }) { _, run ->
            val _ = run.step<Unit>(HealthStep.Popular) {
                online = false
                throw IOException()
            }
        }
        assertFalse(probe.check(plugin) {})
        assertNull(db.plugin.health)
    }

    @Test
    fun check_cancelledProbeLeavesHealthUntouched() = runBlocking {
        val ready = CompletableDeferred<Unit>()
        val probe = PluginHealth(db, { true }) { _, _ ->
            val _ = ready.complete(Unit)
            awaitCancellation()
        }
        val job = launch {
            val _ = probe.check(plugin) {}
        }
        ready.await()
        job.cancelAndJoin()
        assertNull(db.plugin.health)
    }
}
