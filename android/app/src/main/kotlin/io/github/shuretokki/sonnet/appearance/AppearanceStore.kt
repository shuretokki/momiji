package io.github.shuretokki.sonnet.appearance

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.CharacterCodingException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

val Context.appearanceStore: DataStore<Appearance> by dataStore(
    fileName = "appearance.json",
    serializer = AppearanceSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler {
        AppearanceSerializer.defaultValue
    }
)

internal object AppearanceSerializer : Serializer<Appearance> {
    override val defaultValue = Appearance()

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    override suspend fun readFrom(input: InputStream): Appearance {
        try {
            val text = input.readBytes().decodeToString(
                throwOnInvalidSequence = true
            )
            return json.decodeFromString<Appearance>(text)
        } catch (err: SerializationException) {
            throw CorruptionException("Invalid appearance JSON", err)
        } catch (err: CharacterCodingException) {
            throw CorruptionException("Invalid appearance UTF-8", err)
        }
    }

    override suspend fun writeTo(t: Appearance, output: OutputStream) {
        val text = json.encodeToString(Appearance.serializer(), t)
        output.write(text.encodeToByteArray())
        // without a flush, DataStore 1.3 can lose writes on power loss.
        // see https://issuetracker.google.com/346197747
        output.flush()
    }
}
