package io.github.shuretokki.sonnet.reader.comic

import io.github.shuretokki.sonnet.plugin.SourcePicture
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest
import java.util.zip.CRC32

internal const val PICTURE_MIN_HEIGHT_DP = 144
private const val PLACEHOLDER_HEIGHT_RATIO = 1.4f
private const val DIMENSIONS_BYTES = Int.SIZE_BYTES * 2

internal data class ComicSize(val width: Int, val height: Int) {
    fun heightAt(displayWidth: Float) =
        displayWidth * (height.toFloat() / width)
}

internal fun reservedComicHeight(
    displayWidth: Float,
    size: ComicSize?
) = size?.heightAt(displayWidth)
    ?: displayWidth * PLACEHOLDER_HEIGHT_RATIO

internal class ComicSizeStore(private val dir: File) {
    fun read(picture: SourcePicture): ComicSize? = try {
        DataInputStream(file(picture).inputStream()).use { src ->
            val bytes = ByteArray(DIMENSIONS_BYTES)
            src.readFully(bytes)
            if (src.readInt() != bytes.checksum() || src.read() != -1) {
                null
            } else {
                val buf = ByteBuffer.wrap(bytes)
                val size = ComicSize(buf.getInt(), buf.getInt())
                size.takeIf { it.width > 0 && it.height > 0 }
            }
        }
    } catch (_: IOException) {
        null
    }

    fun keep(picture: SourcePicture, size: ComicSize) {
        try {
            val path = Files.createDirectories(dir.toPath())
            val part = Files.createTempFile(path, "size-", ".part")
            try {
                val bytes = ByteBuffer.allocate(DIMENSIONS_BYTES)
                    .putInt(size.width).putInt(size.height).array()
                DataOutputStream(Files.newOutputStream(part)).use {
                    it.write(bytes)
                    it.writeInt(bytes.checksum())
                }
                val _ = Files.move(
                    part,
                    file(picture).toPath(),
                    ATOMIC_MOVE,
                    REPLACE_EXISTING
                )
            } finally {
                val _ = Files.deleteIfExists(part)
            }
        } catch (_: IOException) {
            return
        }
    }

    private fun file(picture: SourcePicture): File {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(picture.cacheKey().encodeToByteArray())
            .toHexString()
        return dir.resolve(hash)
    }
}

private fun ByteArray.checksum() = CRC32()
    .apply { update(this@checksum) }.value.toInt()
