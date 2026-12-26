package io.github.shuretokki.sonnet.storage

import androidx.datastore.core.DataMigration
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import androidx.datastore.dataStoreFile
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import kotlinx.coroutines.runBlocking

/** App that tells a person about a damaged file. */
internal interface RecoveryListener {
    /**
     * Receive one recovery.
     *
     * @param fileName Store file that was damaged.
     * @param restored Whether an older copy was loaded.
     */
    fun onRecovered(fileName: String, restored: Boolean)
}

/**
 * Keep a store with a copy of its last readable file.
 *
 * If a file is damaged, keep it under another name, load that copy or
 * start empty, and tell an app that is a [RecoveryListener].
 *
 * @param fileName Name of this store's file.
 * @param serializer Reader and writer of that file.
 * @return Delegate for one store of this app.
 */
internal fun <T : Any> recoveringDataStore(
    fileName: String,
    serializer: Serializer<T>
) = run {
    lateinit var recovery: StoreRecovery<T>
    dataStore(
        fileName = fileName,
        serializer = serializer,
        corruptionHandler = ReplaceFileCorruptionHandler {
            runBlocking { recovery.recover() }
        },
        produceMigrations = { ctx ->
            recovery = StoreRecovery(
                ctx.dataStoreFile(fileName),
                serializer
            ) {
                (ctx.applicationContext as? RecoveryListener)
                    ?.onRecovered(fileName, restored = it)
            }
            listOf(recovery)
        }
    )
}

internal class StoreRecovery<T : Any>(
    private val file: File,
    private val serializer: Serializer<T>,
    private val onRecoveryResult: (Boolean) -> Unit
) : DataMigration<T> {
    private val backup = file.resolveSibling("${file.name}.good")
    private var backupAttempted = false
    private var restored: Boolean? = null

    override suspend fun shouldMigrate(currentData: T) =
        !backupAttempted

    override suspend fun migrate(currentData: T): T {
        backupAttempted = true
        if (restored == null && file.isFile) {
            try {
                val stage = file.resolveSibling("${backup.name}.tmp")
                val _ = file.copyTo(stage, overwrite = true)
                val dst = backup.toPath()
                val _ = Files.move(stage.toPath(), dst, ATOMIC_MOVE)
            } catch (_: IOException) {
                // if a backup write fails, keep readable data accessible.
            }
        }
        return currentData
    }

    suspend fun recover(): T {
        val copy = file.resolveSibling("${file.name}.damaged")
        val _ = file.copyTo(copy, overwrite = true)
        val saved = try {
            backup.inputStream().use { serializer.readFrom(it) }
        } catch (_: IOException) {
            null
        }
        restored = saved != null
        return saved ?: serializer.defaultValue
    }

    override suspend fun cleanUp() {
        restored?.let(onRecoveryResult)
    }
}
