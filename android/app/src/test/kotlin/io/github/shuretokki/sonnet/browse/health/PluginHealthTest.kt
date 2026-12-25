package io.github.shuretokki.sonnet.browse.health

import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.MemoryPluginStore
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
    fun check_recordsFailedStep() = runBlocking {
        for (step in HealthStep.entries) {
            val seen = mutableListOf<HealthStep>()
            val probe = PluginHealth(db, { true }) { _, at ->
                for (s in HealthStep.entries) {
                    if (s != HealthStep.Code) at(s)
                    if (s == step) throw SourceBroken("Failed")
                }
                HealthOutcome.Working
            }
            val _ = probe.check(plugin) { seen += it }
            val steps = HealthStep.entries.take(step.ordinal + 1)
            val check = db.plugin.health
            assertEquals(steps, seen)
            assertEquals(step, check?.step)
            assertEquals(HealthOutcome.Broken, check?.outcome)
        }
    }

    @Test
    fun check_mapsReportedFailures() = runBlocking {
        val url = plugin.site.toHttpUrl()
        val cases = listOf(
            ChallengeNeeded("Verify", url) {} to
                HealthOutcome.Verification,
            HostApprovalNeeded(emptySet()) to HealthOutcome.Permission,
            SiteFailed("Unavailable") to HealthOutcome.Unavailable,
            IOException() to HealthOutcome.Unavailable
        )
        for ((err, want) in cases) {
            val probe = PluginHealth(db, { true }) { _, _ -> throw err }
            val _ = probe.check(plugin) {}
            assertEquals(want, db.plugin.health?.outcome)
        }
    }

    @Test
    fun check_keepsCoverWarnings() = runBlocking {
        val probe = PluginHealth(db, { true }) { _, at ->
            at(HealthStep.Cover)
            HealthOutcome.MissingCover
        }
        val _ = probe.check(plugin) {}
        val check = db.plugin.health
        assertEquals(HealthOutcome.MissingCover, check?.outcome)
    }

    @Test
    fun check_leavesHealthUntouchedWhenNetworkDrops() = runBlocking {
        var online = true
        val probe = PluginHealth(db, { online }) { _, _ ->
            online = false
            throw IOException()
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
