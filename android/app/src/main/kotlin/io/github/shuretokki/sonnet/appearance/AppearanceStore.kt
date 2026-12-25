package io.github.shuretokki.sonnet.appearance

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.sonnet.storage.JsonSerializer

val Context.appearanceStore: DataStore<Appearance> by dataStore(
    fileName = "appearance.json",
    serializer = AppearanceSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler {
        AppearanceSerializer.defaultValue
    }
)

internal object AppearanceSerializer : Serializer<Appearance> by
JsonSerializer(Appearance(), Appearance.serializer(), "appearance")
