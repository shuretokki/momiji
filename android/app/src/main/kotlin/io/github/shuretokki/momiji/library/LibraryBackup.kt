package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.isHttps
import java.io.InputStream
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okio.buffer
import okio.source

private const val BACKUP_FORMAT = "momiji-library"
private const val LEGACY_BACKUP_VERSION = 1
private const val PLUGIN_BACKUP_VERSION = 2
private const val BACKUP_VERSION = 3
internal const val MAX_BACKUP_BYTES = 16 * 1024 * 1024
private const val MAX_READING_DURATION_MS = 1000 * 366 * DAY_MS

/**
 * Encode library records and plugin identities for transfer.
 *
 * @param plugins List addresses and installed plugin identities.
 * @param settings Portable app preferences, or null for version 2.
 * @return UTF-8 JSON within [MAX_BACKUP_BYTES].
 * @throws IllegalArgumentException If a stored record is invalid.
 * @throws BackupTooLarge If this snapshot exceeds our import limit.
 */
internal fun NovelShelf.encodeBackup(
    plugins: BackupPlugins = BackupPlugins(),
    settings: JsonElement? = null
): ByteArray {
    val rows = novels.filter { it.kept }.map(::BackupNovel)
    val ver = if (settings == null) {
        PLUGIN_BACKUP_VERSION
    } else {
        BACKUP_VERSION
    }
    val doc = LibraryBackup(BACKUP_FORMAT, ver, rows, plugins, settings)
    doc.validate()
    val json = Json.encodeToString(LibraryBackup.serializer(), doc)
    val bytes = json.encodeToByteArray()
    if (bytes.size > MAX_BACKUP_BYTES) throw BackupTooLarge()
    return bytes
}

/**
 * Read and validate a complete backup before any shelf edit.
 *
 * This function closes its stream before decoding JSON.
 *
 * @param stream Stream for a UTF-8 backup document.
 * @return Validated transfer with source identities intact.
 * @throws IllegalArgumentException If this document has invalid JSON
 *     or library data.
 * @throws BackupTooLarge If this document exceeds [MAX_BACKUP_BYTES].
 * @throws UnsupportedBackup If this format or version is unknown.
 * @throws java.nio.charset.CharacterCodingException If bytes contain
 *     invalid UTF-8.
 * @throws java.io.IOException If reading or closing this stream fails.
 */
internal fun readLibraryBackup(stream: InputStream): LibraryBackup {
    val bytes = stream.source().buffer().use {
        if (it.request(MAX_BACKUP_BYTES + 1L)) throw BackupTooLarge()
        it.readByteArray()
    }
    val text = bytes.decodeToString(throwOnInvalidSequence = true)
    val backup = Json.decodeFromString(LibraryBackup.serializer(), text)
    if (backup.formatId != BACKUP_FORMAT ||
        backup.version !in LEGACY_BACKUP_VERSION..BACKUP_VERSION
    ) {
        throw UnsupportedBackup()
    }
    backup.validate()
    return backup
}

private fun LibraryBackup.validate() {
    require(novels.all(BackupNovel::isValid))
    require(plugins.isValid())
    require(
        version != LEGACY_BACKUP_VERSION || plugins == BackupPlugins()
    )
}

/**
 * Apply one confirmed backup against this library's latest shelf.
 *
 * @param backup Validated library and history to merge.
 * @param checks Confirmed frequency, or null to keep saved checks.
 */
internal suspend fun NovelLibrary.importBackup(
    backup: LibraryBackup,
    checks: CheckRate? = null
) {
    updateShelf { it.mergeBackup(backup, checks ?: it.checks) }
}

/**
 * Merge titles by source and path and keep saved checks by default.
 *
 * @param backup Validated library and history to merge.
 * @param checks Check frequency to save with this merge.
 * @return Combined shelf with its selected check frequency.
 */
internal fun NovelShelf.mergeBackup(
    backup: LibraryBackup,
    checks: CheckRate = this.checks
): NovelShelf {
    val byKey = linkedMapOf<NovelKey, NovelRecord>()
    val rows = backup.novels.asSequence().map(BackupNovel::toRecord)
    for (entry in novels.asSequence() + rows) {
        val old = byKey[entry.key]
        byKey[entry.key] = old?.merge(entry) ?: entry
    }
    return copy(novels = byKey.values.toList(), checks = checks)
}

private fun NovelRecord.merge(other: NovelRecord): NovelRecord {
    val row = latestResume(other)
    return copy(
        saved = saved || other.saved,
        pinned = pinned || other.pinned,
        place = row?.place,
        readAtMs = row?.readAtMs ?: maxOf(readAtMs, other.readAtMs),
        readDays = (readDays.toSet() + other.readDays).sorted()
            .takeLast(MAX_READ_DAYS),
        finished = finished + other.finished,
        tracksFinished = row?.tracksFinished
            ?: (tracksFinished || other.tracksFinished),
        learnedKind = learnedKind ?: other.knownKind
            .takeIf { saidKind == null },
        readingDurationMs = maxOf(
            readingDurationMs,
            other.readingDurationMs
        )
    )
}

private fun NovelRecord.latestResume(other: NovelRecord): NovelRecord? =
    when {
        other.place == null -> this.takeIf { place != null }
        place == null || other.readAtMs > readAtMs -> other
        else -> this
    }

internal class BackupTooLarge : IllegalArgumentException()

internal class UnsupportedBackup : IllegalArgumentException()

@Serializable
internal data class LibraryBackup(
    @SerialName("format") val formatId: String,
    val version: Int,
    val novels: List<BackupNovel>,
    @EncodeDefault val plugins: BackupPlugins = BackupPlugins(),
    val settings: JsonElement? = null
)

@Serializable
internal data class BackupNovel(
    val key: NovelKey,
    val name: String,
    val sourceName: String,
    val saved: Boolean = false,
    val pinned: Boolean = false,
    val place: ReadingPlace? = null,
    val readAtMs: Long = 0,
    val readDays: List<Long> = emptyList(),
    val finished: Set<ChapterPath> = emptySet(),
    val tracksFinished: Boolean = false,
    val kind: TitleKind? = null,
    val readingDurationMs: Long = 0
) {
    constructor(novel: NovelRecord) : this(
        key = novel.key,
        name = novel.name,
        sourceName = novel.sourceName,
        saved = novel.saved,
        pinned = novel.pinned,
        place = novel.place,
        readAtMs = novel.readAtMs,
        readDays = novel.readDays,
        finished = novel.finished,
        tracksFinished = novel.tracksFinished,
        kind = novel.knownKind,
        readingDurationMs = novel.readingDurationMs
    )

    /**
     * Check identity and progress bounds before a transfer.
     *
     * @return True when this row has valid library or history data.
     */
    fun isValid(): Boolean = key.isValid() &&
        (saved || place != null || readingDurationMs > 0) &&
        readAtMs >= 0 && readDays.all { it >= 0 } &&
        readingDurationMs in 0..MAX_READING_DURATION_MS &&
        finished.all { it.text.isNotBlank() } &&
        place?.isValid() != false

    /**
     * Restore portable fields and use defaults for device metadata.
     *
     * @return Shelf record for a validated backup title.
     */
    fun toRecord() = NovelRecord(
        key = key,
        name = name,
        sourceName = sourceName,
        saved = saved,
        pinned = pinned,
        place = place,
        readAtMs = readAtMs,
        readDays = readDays.distinct().sorted().takeLast(MAX_READ_DAYS),
        finished = finished,
        tracksFinished = tracksFinished,
        learnedKind = kind,
        readingDurationMs = readingDurationMs
    )
}

private fun NovelKey.isValid(): Boolean =
    (source.listUrl == OWN_FILES || isHttps(source.listUrl)) &&
        source.id.isNotBlank() && path.text.isNotBlank()

private fun ReadingPlace.isValid() =
    path.text.isNotBlank() && listPage > 0 && item >= 0 && offsetPx >= 0
