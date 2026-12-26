package io.github.shuretokki.sonnet.plugin

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest

private val codeFilename = Regex("[0-9a-f]{64}\\.js")

internal class PluginCode(private val directory: File) {
    fun readVerified(revision: Revision): ByteArray {
        val name = "${revision.sha256}.js"
        require(codeFilename.matches(name)) { "Invalid revision hash" }
        val file = File(directory, name)
        check(file.length() <= PLUGIN_LIMIT_BYTES) { "Code too large" }
        if (!file.exists()) throw IOException("Plugin code is missing")
        val bytes = file.readBytes()
        if (sha256(bytes) != revision.sha256) {
            throw IOException("Bad hash")
        }
        return bytes
    }

    fun write(revision: Revision, bytes: ByteArray) {
        val dir = Files.createDirectories(directory.toPath())
        val part = Files.createTempFile(dir, "plugin-", ".part")
        val dst = dir.resolve("${revision.sha256}.js")
        try {
            val _ = Files.write(part, bytes)
            val _ = Files.move(part, dst, ATOMIC_MOVE)
        } finally {
            val _ = Files.deleteIfExists(part)
        }
    }

    fun deleteUnused(usedHashes: Set<String>) {
        for (file in directory.listFiles().orEmpty()) {
            val key = file.nameWithoutExtension
            if (key in usedHashes || !codeFilename.matches(file.name)) {
                continue
            }
            val _ = Files.deleteIfExists(file.toPath())
        }
    }

    fun sha256(bytes: ByteArray): String = MessageDigest
        .getInstance("SHA-256").digest(bytes).toHexString()
}
