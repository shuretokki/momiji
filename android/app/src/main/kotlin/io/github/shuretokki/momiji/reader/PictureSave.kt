package io.github.shuretokki.momiji.reader

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import coil3.disk.DiskCache
import coil3.imageLoader
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.News
import io.github.shuretokki.momiji.design.Notice
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.decodeInlinePicture
import io.github.shuretokki.momiji.reader.comic.loadComicPicture
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal typealias SavePicture = (SourcePicture) -> Unit

/**
 * Keep one file picker for all pictures in a reader and its sheets.
 *
 * @param notices Queue for save results.
 * @return Action that opens Android’s picker for a loaded picture.
 */
@Composable
internal fun rememberPictureSave(notices: Notices): SavePicture {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { answer ->
        val name = pending ?: return@rememberLauncherForActivityResult
        pending = null
        val uri = answer.data?.data.takeIf {
            answer.resultCode == Activity.RESULT_OK
        }
        scope.launch {
            finishPicture(ctx, name, uri, notices)
        }
    }
    return remember(ctx, scope, picker, notices) {
        { pic: SourcePicture ->
            if (!busy && pending == null) {
                busy = true
                val _ = scope.launch {
                    pending = choosePicture(ctx, pic, notices) {
                        picker.launch(it)
                    }
                    busy = false
                }
            }
        }
    }
}

/**
 * Save an illustration on hold. Keep normal taps and drags.
 *
 * @param picture Original picture from a novel chapter.
 * @param save Open a picker for this picture.
 * @return A long press with a matching accessibility action.
 */
@Composable
internal fun Modifier.savePicture(
    picture: SourcePicture,
    save: SavePicture
): Modifier {
    val label = stringResource(R.string.save_picture)
    return semantics {
        onLongClick(label) {
            save(picture)
            true
        }
    }.pointerInput(picture, save) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val held = awaitLongPressOrCancellation(down.id)
            if (held != null) {
                held.consume()
                save(picture)
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
}

private suspend fun choosePicture(
    ctx: Context,
    pic: SourcePicture,
    notices: Notices,
    io: CoroutineDispatcher = Dispatchers.IO,
    launch: (Intent) -> Unit
): String? {
    var copy: File? = null
    try {
        val type = withContext(io) {
            val file =
                File.createTempFile("picture-", null, ctx.cacheDir)
            copy = file
            ctx.stagePicture(pic, file)
        }
        val ext = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(type) ?: throw IOException()
        val save = ActivityResultContracts.CreateDocument(type)
        launch(save.createIntent(ctx, "Momiji.$ext"))
        return copy?.name.also { copy = null }
    } catch (_: ActivityNotFoundException) {
        notices.pictureFailed(R.string.library_picker_failed)
    } catch (_: IllegalArgumentException) {
        notices.pictureFailed()
    } catch (_: IOException) {
        notices.pictureFailed()
    } catch (_: SecurityException) {
        notices.pictureFailed()
    } finally {
        val _ = copy?.delete()
    }
    return null
}

/**
 * Copy original bytes from a source-scoped cache or inline picture.
 *
 * @param pic Picture that loaded in this chapter.
 * @param file Private temporary file for Android's save picker.
 * @return Image type detected from encoded bytes.
 * @throws IOException If no valid picture is available.
 */
internal suspend fun Context.stagePicture(
    pic: SourcePicture,
    file: File
): String {
    if (pic.address.startsWith("data:", true)) {
        file.writeBytes(decodeInlinePicture(pic.address))
    } else {
        val entry = cachedPicture(pic) ?: throw IOException()
        entry.use {
            it.data.toFile().inputStream().use { src ->
                file.outputStream().use { dst -> src.copyTo(dst) }
            }
        }
    }
    val opts =
        BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val _ = BitmapFactory.decodeFile(file.path, opts)
    return opts.outMimeType?.takeIf {
        opts.outWidth > 0 && opts.outHeight > 0
    } ?: throw IOException()
}

private suspend fun Context.cachedPicture(
    pic: SourcePicture
): DiskCache.Snapshot? {
    val cache = imageLoader.diskCache ?: return null
    val key = pic.cacheKey()
    return cache.openSnapshot(key)
        ?: loadComicPicture(pic, prefetch = true)?.let {
            cache.openSnapshot(key)
        }
}

private suspend fun finishPicture(
    ctx: Context,
    name: String,
    uri: Uri?,
    notices: Notices,
    io: CoroutineDispatcher = Dispatchers.IO
) = withContext(io) {
    val file = File(ctx.cacheDir, name)
    try {
        if (uri == null) return@withContext
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
            throw IOException()
        }
        file.inputStream().use { src ->
            val dst = ctx.contentResolver.openOutputStream(uri)
                ?: throw IOException()
            dst.use { src.copyTo(it) }
        }
        notices.show(
            Notice(R.string.picture_saved, R.drawable.solar_check)
        )
    } catch (_: IOException) {
        notices.pictureFailed()
    } catch (_: SecurityException) {
        notices.pictureFailed()
    } finally {
        val _ = file.delete()
    }
}

private fun Notices.pictureFailed(text: Int = R.string.picture_failed) =
    show(Notice(text, R.drawable.solar_danger_circle, News.Failed))
