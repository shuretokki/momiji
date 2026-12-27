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

/**
 * Keep a store that backs up its readable file on opening.
 *
 * If a file is damaged, keep a copy and load a backup or use a
 * default. Notify an app that implements [RecoveryListener] after
 * recovery. If backing up a readable file fails, keep using that file.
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

    /**
     * Preserve a damaged store file and choose data to restore.
     *
     * Replace any existing damaged copy before reading a backup.
     *
     * @return Backup data, or serializer default if reading fails.
     * @throws IOException If copying this damaged file fails.
     */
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
                // if a backup write fails, keep using readable data.
            }
        }
        return currentData
    }

    override suspend fun cleanUp() {
        restored?.let(onRecoveryResult)
    }
}

/** App that receives a storage recovery result. */
internal interface RecoveryListener {
    /**
     * Report whether a store recovered its data or started fresh.
     *
     * @param fileName Store file that was damaged.
     * @param restored True when a backup was read, false when this
     *     store uses its default value.
     */
    fun onRecovered(fileName: String, restored: Boolean)
}
