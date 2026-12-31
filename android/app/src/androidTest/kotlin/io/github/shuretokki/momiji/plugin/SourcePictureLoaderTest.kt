package io.github.shuretokki.momiji.plugin

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import io.github.shuretokki.momiji.reader.stagePicture
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourcePictureLoaderTest {
    private val ctx = InstrumentationRegistry.getInstrumentation()
        .targetContext
    private val gif = "data:image/gif;base64," +
        "R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7"
    private val key =
        SourceKey("https://example.org/plugins.json", "one")

    @Test
    fun intercept_setsMemoryAndDiskKeysForEachSource() = runBlocking {
        for (id in listOf("one", "two")) {
            val pic = SourcePicture(
                gif,
                SourceKey("https://example.org/plugins.json", id)
            )
            val req = ImageRequest.Builder(ctx).data(pic).build()
            val res = ctx.imageLoader.execute(req)
            assertTrue(res is SuccessResult)
            assertEquals(pic.cacheKey(), res.request.memoryCacheKey)
            assertEquals(pic.cacheKey(), res.request.diskCacheKey)
        }
    }

    @Test
    fun stagePicture_keepsOriginalBytesAndType() = runBlocking {
        val file = File.createTempFile("gif", null, ctx.cacheDir)
        try {
            val pic = SourcePicture(gif, key)
            assertEquals("image/gif", ctx.stagePicture(pic, file))
            val bytes = decodeInlinePicture(gif)
            assertArrayEquals(bytes, file.readBytes())
        } finally {
            val _ = file.delete()
        }
    }

    @Test(expected = IOException::class)
    fun stagePicture_rejectsTextWithImageType() = runBlocking {
        val file = File.createTempFile("bad", null, ctx.cacheDir)
        try {
            val url = "data:image/png;base64,dGV4dA=="
            val _ = ctx.stagePicture(SourcePicture(url, key), file)
        } finally {
            val _ = file.delete()
        }
    }
}
