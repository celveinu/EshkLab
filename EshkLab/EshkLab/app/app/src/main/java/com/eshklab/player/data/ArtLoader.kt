package com.eshklab.player.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.Color
import android.graphics.Color as AColor

/** Loads album art for a song uri (embedded art or folder art) and caches it. */
object ArtLoader {

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cached(uri: Uri, size: Int): Bitmap? = cache.get("$uri@$size")

    fun load(context: Context, uri: Uri, size: Int): Bitmap? {
        val key = "$uri@$size"
        cache.get(key)?.let { return it }
        val bitmap = try {
            context.contentResolver.loadThumbnail(uri, Size(size, size), null)
        } catch (e: Exception) {
            null
        }
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
    }

    /** Four vivid colours, one per quadrant of the artwork, used to tint the blobs. */
    fun palette(source: Bitmap): List<Color> {
        val copy: Bitmap? =
            if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) else source
        val soft = copy ?: return emptyList()

        val n = 32
        val small = Bitmap.createScaledBitmap(soft, n, n, true)
        val px = IntArray(n * n)
        small.getPixels(px, 0, n, 0, 0, n, n)

        val half = n / 2
        val out = ArrayList<Color>(4)
        for (qy in 0..1) {
            for (qx in 0..1) {
                var r = 0L
                var g = 0L
                var b = 0L
                var count = 0
                for (y in qy * half until qy * half + half) {
                    for (x in qx * half until qx * half + half) {
                        val p = px[y * n + x]
                        r += AColor.red(p)
                        g += AColor.green(p)
                        b += AColor.blue(p)
                        count++
                    }
                }
                val hsv = FloatArray(3)
                AColor.RGBToHSV((r / count).toInt(), (g / count).toInt(), (b / count).toInt(), hsv)
                hsv[1] = hsv[1].coerceIn(0.5f, 1f)
                hsv[2] = hsv[2].coerceIn(0.6f, 1f)
                out.add(Color(AColor.HSVToColor(hsv)))
            }
        }
        return out
    }
}
