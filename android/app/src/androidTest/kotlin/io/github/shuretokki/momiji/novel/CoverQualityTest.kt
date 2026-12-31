package io.github.shuretokki.momiji.novel

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Size
import io.github.shuretokki.momiji.appearance.CoverQuality
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CoverQualityTest {
    @Test
    fun highEnlargesNearTargetCovers() = runBlocking {
        val src = Bitmap.createBitmap(9, 9, Bitmap.Config.ARGB_8888)
        val high = CoverSharpening(CoverQuality.High)
        val auto = CoverSharpening(CoverQuality.Auto)
        val size = Size(10, 10)
        assertEquals(9, auto.transform(src, size).width)
        assertEquals(10, high.transform(src, size).width)
    }

    @Test
    fun highHonorsPixelLimitsAndKeepsFullSizeCovers() = runBlocking {
        val src = Bitmap.createBitmap(2, 6, Bitmap.Config.ARGB_8888)
        val high = CoverSharpening(CoverQuality.High)
        assertSame(src, high.transform(src, Size(2, 6)))
        assertSame(src, high.transform(src, Size(1440, 4320)))
        val crop = high.transform(src, Size(4, 18))
        assertEquals(6, crop.width)
        assertEquals(18, crop.height)
    }

    @Test
    fun fallbackCannotReplaceOriginalOrOtherSizes() = runBlocking {
        val gif = "data:image/gif;base64," +
            "R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7"
        val key = SourceKey("https://example.org/plugins.json", "one")
        val broken = "data:image/gif;base64,dGV4dA=="
        val bad = SourcePicture(broken, key, gif)
        val pic = SourcePicture(gif.replace("P///", "P8AA"), key)
        val high = CoverQuality.High
        val spare = load(bad, 8, high)
        val good = load(pic, 8, high)
        val thumb = SourcePicture(gif, key)
        assertEquals(thumb.cacheKey(), spare.request.diskCacheKey)
        val full = good.memoryCacheKey
        assertEquals(pic.cacheKey(), full?.extras?.get("picture"))
        assertNotEquals(spare.memoryCacheKey, full)
        assertNotEquals(load(pic, 16, high).memoryCacheKey, full)
        val auto = load(pic, 8, CoverQuality.Auto)
        assertNotEquals(auto.memoryCacheKey, full)
    }

    private suspend fun load(
        pic: SourcePicture,
        size: Int,
        quality: CoverQuality
    ): SuccessResult {
        val ctx = InstrumentationRegistry.getInstrumentation()
            .targetContext
        val req = ImageRequest.Builder(ctx).data(pic).size(size)
            .memoryCacheKey("banner:$quality").build()
        return ctx.imageLoader.execute(req) as SuccessResult
    }
}
