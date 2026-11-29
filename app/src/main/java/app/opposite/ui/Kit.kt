package app.opposite.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.opposite.BuildConfig
import app.opposite.domain.Tx
import app.opposite.ui.art.Sk
import app.opposite.ui.theme.C
import app.opposite.ui.theme.Sh
import app.opposite.ui.theme.T
import kotlin.math.sin
import kotlin.random.Random

val LocalRu = compositionLocalOf { true }

/** Inline bilingual text. */
@Composable
fun t(ru: String, en: String) = if (LocalRu.current) ru else en

@Composable
fun Tx.s() = this(LocalRu.current)

/** Pictures stop moving for screenshots and tests. */
object Still { var on = BuildConfig.SHOTS }

/** Seconds since the screen appeared, ticking every frame (frozen when [Still.on]). */
@Composable
fun rememberSeconds(): State<Float> {
    val s = remember { mutableFloatStateOf(0f) }
    if (!Still.on) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { s.floatValue = (it - start) / 1e9f }
    }
    return s
}

/** Draws a picture made in its own w×h units, scaled to the width; taps come back in picture units. */
@Composable
fun Picture(w: Float, h: Float, modifier: Modifier = Modifier, fill: Boolean = true, onTap: ((Float, Float) -> Unit)? = null, draw: Sk.(DrawScope) -> Unit) {
    var m = (if (fill) modifier.fillMaxWidth() else modifier).aspectRatio(w / h)
    if (onTap != null) m = m.pointerInput(w, h) {
        detectTapGestures { o -> val k = size.width / w; onTap(o.x / k, o.y / k) }
    }
    Canvas(m) {
        val k = size.width / w
        withTransform({ scale(k, k, Offset.Zero) }) { Sk(this).draw(this) }
    }
}

/**
 * A picture in two layers: [still] is drawn once into a bitmap (again only when the composition hands
 * new lambdas or the size changes), [live] is drawn over it every frame with the seconds. The seconds are
 * read only while drawing, so a ticking picture doesn't recompose its screen.
 */
@Composable
fun LayeredPicture(w: Float, h: Float, modifier: Modifier = Modifier, fill: Boolean = true, onTap: ((Float, Float) -> Unit)? = null, still: Sk.() -> Unit, live: Sk.(Float) -> Unit = {}) {
    val time = rememberSeconds()
    var m = (if (fill) modifier.fillMaxWidth() else modifier).aspectRatio(w / h)
    if (onTap != null) m = m.pointerInput(w, h) {
        detectTapGestures { o -> val k = size.width / w; onTap(o.x / k, o.y / k) }
    }
    androidx.compose.foundation.layout.Spacer(m.drawWithCache {
        val k = size.width / w
        val img = ImageBitmap(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
        CanvasDrawScope().draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(img), size) {
            withTransform({ scale(k, k, Offset.Zero) }) { Sk(this).still() }
        }
        onDrawBehind {
            drawImage(img)
            withTransform({ scale(k, k, Offset.Zero) }) { Sk(this).live(time.value) }
        }
    })
}

/**
 * A screen that doesn't scroll as a whole: [top], then the picture in whatever height is left (pictures
 * inside should pass `fill = false` so they fit it), then [below] at its own height but no taller than
 * [maxBelow] of the screen; only [below] scrolls, and only when it is longer than that.
 */
@Composable
fun PictureScreen(
    modifier: Modifier = Modifier,
    belowScroll: androidx.compose.foundation.ScrollState = rememberScrollState(),
    maxBelow: Float = .5f,
    top: @Composable ColumnScope.() -> Unit,
    picture: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    below: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxSize()) {
        val limit = maxHeight * maxBelow
        Column(Modifier.fillMaxSize()) {
            top()
            Box(Modifier.weight(1f, fill = false).fillMaxWidth(), contentAlignment = Alignment.Center, content = picture)
            Column(Modifier.fillMaxWidth().heightIn(max = limit).verticalScroll(belowScroll), content = below)
        }
    }
}

/**
 * The winter-evening blue behind every screen: lighter at the top with a faint warm glow, deeper below,
 * a scatter of snowflakes and a few gold sparks (all drawn once).
 */
fun Modifier.festiveBg(): Modifier = drawWithCache {
    val grad = Brush.verticalGradient(listOf(Color(0xFF2E4C8C), Color(0xFF223E78), C.bg, Color(0xFF15264E)))
    val lamp = Brush.radialGradient(listOf(Color(0x26FFD890), Color(0x0CFFC060), Color.Transparent), Offset(size.width * .5f, -size.width * .1f), size.width * 1.1f)
    val r = Random(12)
    val sparks = List(40) { Triple(Offset(r.nextFloat() * size.width, r.nextFloat() * size.height), (1f + r.nextFloat() * 1.6f) * density, .12f + r.nextFloat() * .22f) }
    val stars = List(28) { Triple(Offset(r.nextFloat() * size.width, r.nextFloat() * size.height), (3f + r.nextFloat() * 3f) * density, .10f + r.nextFloat() * .10f) }
    onDrawBehind {
        drawRect(grad)
        drawRect(lamp)
        for ((o, rad, a) in sparks) drawCircle(C.gold.copy(alpha = a * .8f), rad, o)
        // snowflakes: three crossed strokes each
        for ((o, rad, a) in stars) for (k in 0 until 3) {
            val ang = k * Math.PI.toFloat() / 3
            val dx = kotlin.math.cos(ang) * rad * 1.6f; val dy = kotlin.math.sin(ang) * rad * 1.6f
            drawLine(Color.White.copy(alpha = a), Offset(o.x - dx, o.y - dy), Offset(o.x + dx, o.y + dy), 1.1f * density)
        }
    }
}

/**
 * A cream New Year postcard: warm paper, a gold edge with a hairline inside it, and with [ribbon] a red
 * ribbon across the top-right corner. Text styles inside turn dark (see LocalOnPaper).
 */
@Composable
fun Postcard(
    modifier: Modifier = Modifier,
    ribbon: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = Sh.Md,
    onClick: (() -> Unit)? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier.fillMaxWidth().shadow(8.dp, shape, ambientColor = Color(0xFF06102A), spotColor = Color(0xFF06102A)).clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF8EA), Color(0xFFF4E5C8))))
            .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFFF3D483), Color(0xFFB8862E), Color(0xFFF3D483))), shape)
            .drawWithCache {
                val inset = 4.dp.toPx()
                val corner = 10.dp.toPx()
                val band = 9.dp.toPx()
                val reach = 44.dp.toPx()
                val ribbonPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width - reach, 0f); lineTo(size.width - reach + band * 1.41f, 0f)
                    lineTo(size.width, reach - band * 1.41f); lineTo(size.width, reach); close()
                }
                onDrawBehind {
                    drawRoundRect(Color(0x99C9A04A), Offset(inset, inset), androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
                        androidx.compose.ui.geometry.CornerRadius(corner), style = androidx.compose.ui.graphics.drawscope.Stroke(.8.dp.toPx()))
                    if (ribbon) {
                        drawPath(ribbonPath, Brush.linearGradient(listOf(Color(0xFFD7343E), C.ribbon, Color(0xFF8E1520)), Offset(size.width - reach, 0f), Offset(size.width, reach)))
                        drawPath(ribbonPath, Color(0xFFF3D483), style = androidx.compose.ui.graphics.drawscope.Stroke(.8.dp.toPx()))
                    }
                }
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(app.opposite.ui.theme.LocalOnPaper provides true) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

/** A string of coloured bulbs sagging across the top of a screen. */
@Composable
fun Garland(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val cols = listOf(Color(0xFFFF5A4A), Color(0xFFFFD24A), Color(0xFF5AD67A), Color(0xFF5AA8FF), Color(0xFFFF8AD8))
        val n = 3
        val seg = size.width / n
        val wire = androidx.compose.ui.graphics.Path()
        for (i in 0 until n) {
            val x0 = i * seg
            if (i == 0) wire.moveTo(x0, 2.dp.toPx())
            wire.quadraticTo(x0 + seg / 2, 14.dp.toPx(), x0 + seg, 2.dp.toPx())
        }
        drawPath(wire, Color(0xFF1C2A1C), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
        var b = 0
        for (i in 0 until n) for (j in 1..5) {
            val t = j / 6f
            val x = i * seg + seg * t
            val y = 2.dp.toPx() + 2 * (1 - t) * t * 12.dp.toPx() * 2 / 2
            val col = cols[b++ % cols.size]
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .45f), Color.Transparent), Offset(x, y + 5.dp.toPx()), 9.dp.toPx()), 9.dp.toPx(), Offset(x, y + 5.dp.toPx()))
            drawRect(Color(0xFF2A2A2A), Offset(x - 1.6f * density, y), androidx.compose.ui.geometry.Size(3.2f * density, 2.6f * density))
            drawOval(col, Offset(x - 2.6f * density, y + 2.2f * density), androidx.compose.ui.geometry.Size(5.2f * density, 7f * density))
            drawCircle(Color.White.copy(alpha = .7f), 1f * density, Offset(x - 1f * density, y + 4.4f * density))
        }
    }
}

/** Slow falling snow over a picture. */
@Composable
fun Snow(modifier: Modifier = Modifier, flakes: Int = 70) {
    if (Still.on) return
    val time = rememberSeconds()
    val seeds = remember { val r = Random(3); List(flakes) { floatArrayOf(r.nextFloat(), r.nextFloat(), .5f + r.nextFloat() * 1.6f, .25f + r.nextFloat() * .5f, r.nextFloat() * 6f) } }
    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        for (f in seeds) {
            val y = ((f[1] * size.height + t * f[3] * 38f) % (size.height + 8f)) - 4f
            val x = (f[0] * size.width + sin(t * .6f + f[4]) * 9f)
            drawCircle(Color.White.copy(alpha = .85f), f[2] * density * .9f, Offset(x, y))
        }
    }
}

@Composable
fun WarmButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.clip(Sh.Sm)
            .background(if (enabled) Brush.verticalGradient(listOf(Color(0xFFFFD877), C.warm, Color(0xFFE0A93C))) else Brush.linearGradient(listOf(C.warm.copy(alpha = .35f), C.warm.copy(alpha = .35f))))
            .border(1.dp, Color(0x66FFF4CC), Sh.Sm).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.Button, color = C.onWarm, textAlign = TextAlign.Center) }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, dark: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.clip(Sh.Sm).border(1.dp, if (dark && !app.opposite.ui.theme.LocalOnPaper.current) C.line else Color(0xFFC9B99D), Sh.Sm).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = T.Button, color = if (dark && !app.opposite.ui.theme.LocalOnPaper.current) C.ink else C.paperInk, textAlign = TextAlign.Center) }
}

/** A cream bottom sheet over a dimmed screen; tap outside to close. */
@Composable
fun PaperSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0x8C03060E)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss))
    }
    AnimatedVisibility(visible, enter = slideInVertically { it / 3 } + fadeIn(), exit = slideOutVertically { it / 3 } + fadeOut()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().clip(Sh.Sheet).background(C.paper)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
                content = content,
            )
        }
    }
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) = Text("❄  " + text.uppercase(), style = T.Eyebrow, modifier = modifier)
