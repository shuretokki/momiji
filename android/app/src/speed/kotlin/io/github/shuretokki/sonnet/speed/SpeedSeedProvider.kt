package io.github.shuretokki.sonnet.speed

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import kotlinx.coroutines.runBlocking

class SpeedSeedProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val ctx = checkNotNull(context).applicationContext
        val app = ctx as SonnetApplication
        val mark = app.filesDir.resolve("speed-seeded")
        if (!mark.exists()) {
            runBlocking { app.seedSpeedContent() }
            mark.writeText("")
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Nothing = error("Speed seed is private")

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Nothing =
        error("Speed seed is private")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Nothing = error("Speed seed is private")

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Nothing = error("Speed seed is private")
}
