package app.opposite.ui.art

import android.content.Context
import android.content.res.AssetManager
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * The painted pictures (watercolour and gouache, made with Codex image generation) in `assets/art` (WebP).
 * Backgrounds and sprites are painted; everything that changes (light in windows, sparkles, garland bulbs,
 * tap areas, ornament placement) is still drawn in code on top, in the pictures' own units.
 */
object Art {
    @Volatile private var am: AssetManager? = null
    private val cache = HashMap<String, ImageBitmap?>()

    fun init(context: Context) { am = context.applicationContext.assets }

    /** A painted picture by name, decoded once; null if it isn't there. */
    fun img(name: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(name) {
            runCatching { am?.open("art/$name.webp")?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
}

/** A wall colour or curtain colour laid over a painted neutral, keeping the brush texture. */
fun tint(color: Color) = ColorFilter.tint(color, BlendMode.Modulate)

/** Draws [name] stretched into (x, y, w, h). Returns false when the picture is missing. */
fun Sk.image(name: String, x: Float, y: Float, w: Float, h: Float, alpha: Float = 1f, filter: ColorFilter? = null): Boolean {
    val im = Art.img(name) ?: return false
    ds.withTransform({ translate(x, y); scale(w / im.width, h / im.height, androidx.compose.ui.geometry.Offset.Zero) }) {
        drawImage(im, IntOffset.Zero, IntSize(im.width, im.height), IntOffset.Zero, IntSize(im.width, im.height), alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.High)
    }
    return true
}

/** Like [image], but only the part of the picture inside [clip] is drawn. */
fun Sk.image(name: String, x: Float, y: Float, w: Float, h: Float, clip: Rect, alpha: Float = 1f, filter: ColorFilter? = null): Boolean {
    var ok = false
    ds.clipRect(clip.left, clip.top, clip.right, clip.bottom) { ok = image(name, x, y, w, h, alpha, filter) }
    return ok
}

/** Aspect of a painted picture (width / height), or null when missing. */
fun aspect(name: String): Float? = Art.img(name)?.let { it.width.toFloat() / it.height }

/** A sprite standing on (cx, bottom), [height] tall. */
fun Sk.sprite(name: String, cx: Float, bottom: Float, height: Float, alpha: Float = 1f): Boolean {
    val a = aspect(name) ?: return false
    val w = height * a
    return image(name, cx - w / 2, bottom - height, w, height, alpha)
}

/** A sprite fitted into [box] keeping its aspect, centred across and resting on the box's bottom. */
fun Sk.spriteIn(name: String, box: Rect, alpha: Float = 1f): Boolean {
    val a = aspect(name) ?: return false
    var w = box.width
    var h = w / a
    if (h > box.height) { h = box.height; w = h * a }
    return image(name, box.center.x - w / 2, box.bottom - h, w, h, alpha)
}
