package io.github.shuretokki.momiji.settings

import android.content.Context
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.appearanceStore
import io.github.shuretokki.momiji.appearance.textPercents
import io.github.shuretokki.momiji.library.CheckRate
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.reader.readerSettings
import io.github.shuretokki.momiji.reader.updateReaderSettings
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject

private const val APPEARANCE = "appearance"
private const val READER = "reader"
private const val CHECKS = "checks"
private const val ICON = "launcherIcon"
private const val READER_CONTROLS = "knowsControls"
private val json = Json { encodeDefaults = true }

internal class BackupPreferences private constructor(
    private val fields: JsonObject
) {
    val checks get() = decode(CheckRate.serializer(), fields[CHECKS])
    val icon get() = LauncherIcon.entries.firstOrNull {
        JsonPrimitive(it.name) == fields[ICON]
    }

    /**
     * Apply valid appearance choices to saved preferences.
     *
     * @param saved Appearance on this device.
     * @return Merged preferences with saved values for missing or
     *     invalid fields.
     */
    fun mergeAppearance(saved: Appearance): Appearance = restoreFields(
        Appearance.serializer(),
        saved,
        fields[APPEARANCE]
    ) {
        val scale = it.textPercent
        scale in textPercents || scale == saved.textPercent
    }

    /**
     * Apply valid reading choices and keep local control hints.
     *
     * @param saved Reader and comic preferences on this device.
     * @return Merged preferences with saved values for missing or
     *     invalid fields.
     */
    fun mergeReader(saved: ReaderSettings): ReaderSettings {
        val prefs = fields[READER] as? JsonObject ?: return saved
        return restoreFields(
            ReaderSettings.serializer(),
            saved,
            JsonObject(prefs - READER_CONTROLS)
        ) { it == it.clamped() }
    }

    companion object {
        /**
         * Prepare preferences after a person opts in.
         *
         * @param section Settings section from a library backup.
         * @param replace Whether to apply settings from this backup.
         * @return Preferences to apply, or null if replacement is off
         *     or this backup has no settings object.
         */
        fun fromImport(
            section: JsonElement?,
            replace: Boolean
        ): BackupPreferences? = if (replace && section is JsonObject) {
            BackupPreferences(section)
        } else {
            null
        }
    }
}

/**
 * Copy portable preferences without local reader hints.
 *
 * @param appearance Saved appearance preferences.
 * @param reader Saved reading preferences with comic display choices.
 * @param checks Saved frequency of checks for new chapters.
 * @param icon Android launcher choice, or null if none is enabled.
 * @return Settings section for a library backup.
 */
internal fun encodeBackupPreferences(
    appearance: Appearance,
    reader: ReaderSettings,
    checks: CheckRate,
    icon: LauncherIcon?
): JsonObject = buildJsonObject {
    put(
        APPEARANCE,
        json.encodeToJsonElement(Appearance.serializer(), appearance)
    )
    val read = json.encodeToJsonElement(
        ReaderSettings.serializer(),
        reader
    )
    put(READER, JsonObject(read.jsonObject - READER_CONTROLS))
    val rate = json.encodeToJsonElement(CheckRate.serializer(), checks)
    put(CHECKS, rate)
    if (icon != null) put(ICON, JsonPrimitive(icon.name))
}

/**
 * Read current app preferences for export.
 *
 * @param checks Check frequency from this library snapshot.
 * @param icon Launcher choice read on Android's main thread.
 * @return Settings section for a library backup.
 */
internal suspend fun Context.backupPreferences(
    checks: CheckRate,
    icon: LauncherIcon?
): JsonObject = encodeBackupPreferences(
    appearanceStore.data.first(),
    readerSettings.first(),
    checks,
    icon
)

/**
 * Save confirmed appearance, reader, and launcher settings.
 *
 * @param preferences Confirmed settings from a library backup.
 * @return True if every attempted change succeeds.
 */
internal suspend fun Context.restorePreferences(
    preferences: BackupPreferences
): Boolean {
    val app = savePreference {
        val _ = appearanceStore.updateData(preferences::mergeAppearance)
    }
    val read = savePreference {
        updateReaderSettings(preferences::mergeReader)
    }
    val icon = savePreference {
        preferences.icon?.let { LauncherIcons(this).select(it) }
    }
    return app && read && icon
}

private suspend fun savePreference(work: suspend () -> Unit): Boolean =
    try {
        work()
        true
    } catch (_: IOException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: SecurityException) {
        false
    }

private fun <T> restoreFields(
    codec: KSerializer<T>,
    saved: T,
    section: JsonElement?,
    valid: (T) -> Boolean
): T {
    val patch = section as? JsonObject ?: return saved
    val base = json.encodeToJsonElement(codec, saved).jsonObject
    val next = base.restoreFields(patch) {
        decode(codec, it)?.let(valid) == true
    }
    return json.decodeFromJsonElement(codec, next)
}

private fun JsonObject.restoreFields(
    patch: JsonObject,
    accepts: (JsonObject) -> Boolean
): JsonObject {
    var next = this
    for ((key, value) in patch) {
        val old = this[key] ?: continue
        val field = if (old is JsonObject && value is JsonObject) {
            old.restoreFields(value) {
                accepts(JsonObject(next + (key to it)))
            }
        } else {
            value.takeIf { old.matchesShape(it) }
        }
        if (field != null) {
            val doc = JsonObject(next + (key to field))
            if (accepts(doc)) next = doc
        }
    }
    return next
}

private fun JsonElement.matchesShape(other: JsonElement): Boolean {
    if (this !is JsonPrimitive || other !is JsonPrimitive) return false
    return this == JsonNull || other == JsonNull ||
        isString == other.isString
}

private fun <T> decode(codec: KSerializer<T>, value: JsonElement?): T? =
    try {
        value?.let { json.decodeFromJsonElement(codec, it) }
    } catch (_: SerializationException) {
        null
    }
