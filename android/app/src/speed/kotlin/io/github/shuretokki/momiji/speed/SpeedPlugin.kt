package io.github.shuretokki.momiji.speed

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Base64
import java.io.ByteArrayOutputStream

private const val PICTURE_WIDTH_PX = 512
private const val PICTURE_HEIGHT_PX = 2048
private const val BAND_HEIGHT_PX = 128
private const val PNG_QUALITY = 100

private const val COMIC_PAGES = 12
private const val TEXT_PARAGRAPHS = 400
private const val NOVEL_PARAGRAPHS = 20
private const val NOVEL_CHAPTERS = 1500
private const val POPULAR_TITLES = 60

private const val INLINE_PICTURE_LIMIT_BYTES = 200_000

internal fun speedPlugin(): String {
    val pages = List(COMIC_PAGES, ::comicPage)
        .joinToString(",") { "\"$it\"" }
    return """
        const links = Array.from(
          { length: $POPULAR_TITLES },
          (_, i) => ({
            name: "Popular Sample " + (i + 1), path: "/popular-" + i,
          }),
        );
        const titles = {
          "/long": "A Long Novel", "/comic": "B Sample Comic",
          "/text": "C Text Sample",
        };
        const chapter = (path, i) => ({
          name: "Chapter " + (i + 1), path: path + "/" + (i + 1),
          chapterNumber: i + 1,
        });
        module.exports.default = {
          id: "speed-samples",
          popularNovels: async (page) => page === 1 ? links : [],
          searchNovels: async (term) => links.filter(({ name }) =>
            name.toLowerCase().includes(term.toLowerCase())),
          parseNovel: async (path) => ({
            name: titles[path] || "Sample Novel", path,
            chapters: Array.from({ length: path === "/long"
              ? $NOVEL_CHAPTERS : 1 }, (_, i) => chapter(path, i)),
          }),
          parseChapter: async (path) => path.startsWith("/comic/")
            ? { pages: [$pages] }
            : Array.from({ length: path.startsWith("/text/")
              ? $TEXT_PARAGRAPHS : $NOVEL_PARAGRAPHS }, (_, i) =>
                i === 0 && path === "/long/2"
                  ? "<p>Chapter two starts at dawn.</p>"
                  : "<p>Sample paragraph " + (i + 1) + ". " +
                "Sunlight crossed a quiet harbor.</p>"
              ).join(""),
        };
    """.trimIndent()
}

private fun comicPage(i: Int): String {
    val bitmap = Bitmap.createBitmap(
        PICTURE_WIDTH_PX,
        PICTURE_HEIGHT_PX,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    val paint = Paint()
    for (y in 0 until PICTURE_HEIGHT_PX step BAND_HEIGHT_PX) {
        val even = (y / BAND_HEIGHT_PX + i) % 2 == 0
        paint.color = if (even) Color.BLUE else Color.GREEN
        canvas.drawRect(
            0f,
            y.toFloat(),
            PICTURE_WIDTH_PX.toFloat(),
            (y + BAND_HEIGHT_PX).toFloat(),
            paint
        )
    }
    val buf = ByteArrayOutputStream()
    check(bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, buf))
    bitmap.recycle()
    val b64 = Base64.encodeToString(buf.toByteArray(), Base64.NO_WRAP)
    check(b64.length < INLINE_PICTURE_LIMIT_BYTES)
    return "data:image/png;base64,$b64"
}
