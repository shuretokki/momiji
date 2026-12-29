package io.github.shuretokki.momiji.update

import java.util.concurrent.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val DAY_MS = 86_400_000L
private const val HASH =
    "sha256:ba7816bf8f01cfea414140de5dae2223" +
        "b00361a396177a9cb410ff61f20015ad"
private const val STANDARD = "momiji-0.0.10.apk"
private const val OFFLINE = "momiji-0.0.10-offline.apk"

private fun release(vararg names: String): String {
    val assets = names.joinToString(",") {
        """{"name":"$it","size":3,"state":"uploaded",
            "digest":"$HASH"}"""
    }
    return """
        {
            "tag_name":"v0.0.10",
            "draft":false,
            "prerelease":false,
            "body":"Extra release fields",
            "assets":[$assets]
        }
    """.trimIndent()
}

class UpdateTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun manualChecksBypassDailyLimitAndClockRollbackRecovers() {
        assertTrue(checkDue(false, 1, 0))
        assertFalse(checkDue(false, DAY_MS, 1))
        assertTrue(checkDue(false, DAY_MS + 1, 1))
        assertTrue(checkDue(true, 2, 1))
        assertTrue(checkDue(false, 1, 2))
    }

    @Test
    fun bothEditionsOfferOnlyTheirOwnApk() {
        val text = release(OFFLINE, "mapping.txt", STANDARD)
        assertEquals(STANDARD, selectUpdate(text, 10, false)?.name)
        assertEquals(OFFLINE, selectUpdate(text, 10, true)?.name)
        assertEquals(11L, selectUpdate(text, 10, true)?.code)
        assertNull(selectUpdate(text, 11, true))
        assertNull(selectUpdate(text, 12, false))
    }

    @Test
    fun rejectMissingDuplicateAndInvalidPackages() {
        val valid = release(STANDARD)
        listOf(
            release(OFFLINE),
            release(STANDARD, STANDARD),
            valid.replace(HASH, "invalid"),
            valid.replace("uploaded", "starter"),
            valid.replace(":3", ":200000001"),
            valid.replace("false", "true"),
            valid.replace("v0.0.10", "v0.0.10-beta"),
            valid.replace("v0.0.10", "v0.0.10/.."),
            "invalid"
        ).forEach { text ->
            val _ = assertThrows(IllegalArgumentException::class.java) {
                val _ = selectUpdate(text, 1, false)
            }
        }
        val _ = assertThrows(IllegalArgumentException::class.java) {
            val _ = selectUpdate(valid, 1, true)
        }
    }

    @Test
    fun acceptOnlyExpectedSizeAndDigest() {
        val file = folder.newFile()
        val update = Update("0.0.10", STANDARD, 3, HASH)
        update.verifyTo("abc".byteInputStream(), file) {}
        assertEquals("abc", file.readText())
        for (bad in listOf("ab", "bad", "abcd")) {
            val _ = assertThrows(IllegalArgumentException::class.java) {
                update.verifyTo(bad.byteInputStream(), file) {}
            }
        }
    }

    @Test
    fun cancellationInterruptsDownloadBeforeFirstWrite() {
        val file = folder.newFile()
        val update = Update("0.0.10", STANDARD, 3, HASH)
        val _ = assertThrows(CancellationException::class.java) {
            update.verifyTo("abc".byteInputStream(), file) {
                throw CancellationException()
            }
        }
        assertEquals(0L, file.length())
    }
}
