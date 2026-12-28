package io.github.shuretokki.momiji.plugin

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest

private val codeFilename = Regex("[0-9a-f]{64}\\.js")

internal class PluginCode(private val directory: File) {
    /**
     * Read code only if its size and saved hash pass validation.
     *
     * @param revision Revision with a lowercase hex SHA-256 hash.
     * @return Stored bytes that match this revision's hash.
     * @throws IOException If code is missing, unreadable or mismatched.
     */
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

    /**
     * Publish complete code under its hash without exposing a partial
     * file.
     *
     * @param revision Revision whose hash names this file.
     * @param bytes Code whose hash has already been computed.
     */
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

    /**
     * Remove stored code that no kept revision references.
     *
     * @param usedHashes Hashes to keep, including revisions for undo.
     */
    fun deleteUnused(usedHashes: Set<String>) {
        for (file in directory.listFiles().orEmpty()) {
            val key = file.nameWithoutExtension
            if (key in usedHashes || !codeFilename.matches(file.name)) {
                continue
            }
            val _ = Files.deleteIfExists(file.toPath())
        }
    }

    /**
     * Name stored code by its contents for later verification.
     *
     * @param bytes Code contents to hash.
     * @return SHA-256 digest in lowercase hexadecimal.
     */
    fun sha256(bytes: ByteArray): String = MessageDigest
        .getInstance("SHA-256").digest(bytes).toHexString()
}
