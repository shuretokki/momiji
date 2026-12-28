package io.github.shuretokki.momiji.plugin

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourcePictureLoaderTest {
    @Test
    fun intercept_setsMemoryAndDiskKeysForEachSource() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation()
            .targetContext
        val gif = "data:image/gif;base64," +
            "R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7"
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
}
