package app.opposite.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import app.opposite.domain.Resident
import androidx.compose.ui.geometry.Rect
import app.opposite.domain.Thing

const val ROOM_W = 360f
const val ROOM_H = 250f

private val WALL_ITEMS = setOf("shelf", "clock", "frame", "garland", "coat")
private val SHADOW = mapOf("piano" to 66f, "bed" to 66f, "table" to 56f, "desk" to 62f, "sewing" to 60f, "aquarium" to 54f, "armchair" to 50f, "tree" to 50f, "chess" to 46f, "radio" to 38f, "tv" to 32f, "gifts" to 40f, "easel" to 36f, "rocket" to 34f, "boots" to 30f)

/** Where the floor meets the wall in room_bg.webp, as a share of its height (measured from the painting). */
private const val BG_FLOOR = .80f
private const val FLOOR_Y = 196f

/** Wall (tinted to the neighbour's wallpaper colour) and floor, in room units, painted. False if missing. */
private fun Sk.paintedBackdrop(r: Resident): Boolean {
    val im = Art.img("room_bg") ?: return false
    val iw = im.width.toFloat(); val ih = im.height.toFloat()
    val k = maxOf(ROOM_W / iw, FLOOR_Y / (ih * BG_FLOOR), (ROOM_H - FLOOR_Y) / (ih * (1 - BG_FLOOR)))
    val w = iw * k; val h = ih * k
    val x = (ROOM_W - w) / 2; val y = FLOOR_Y - h * BG_FLOOR
    val wall = c(r.wall).shade(.12f)
    image("room_bg", x, y, w, h, Rect(0f, 0f, ROOM_W, FLOOR_Y), filter = tint(wall))
    image("room_bg", x, y, w, h, Rect(0f, FLOOR_Y, ROOM_W, ROOM_H))
    return true
}

/** The room backdrop squeezed into (x, y, w, h) — for the little lit windows of the facade. */
fun Sk.roomBackdrop(r: Resident, x: Float, y: Float, w: Float, h: Float) = group(x, y, w / ROOM_W) {
    if (!paintedBackdrop(r)) rect(0f, 0f, ROOM_W, ROOM_H, c(r.wall).shade(.15f))
}

/** Person [i] of [r]'s room, feet at (cx, floor); [k] scales from room units. Painted, or drawn if missing. */
fun Sk.personSprite(r: Resident, i: Int, cx: Float, floor: Float, k: Float = 1f) {
    val p = r.people[i]
    val h = (if (p.sit) 108f else 125f) * (if (p.kid) .72f else 1f) * k
    if (!sprite("p${r.day}_$i", cx, floor, h)) group(cx, floor, k) { person(p, mini = k < .6f) }
}

/**
 * A neighbour's room seen from outside, through their window: painted wall and floor, furniture and the
 * people (painted sprites at their places), a sparkle on the clue until it's found, the hidden tangerine,
 * lamplight, then the painted window frame and curtains on top. [t] is seconds, for the sparkle.
 */
fun Sk.room(r: Resident, clueFound: Boolean, mandarinFound: Boolean, t: Float, layer: Int = 0) {
    if (layer == 2) { clueSparkle(r, clueFound, t); return }
    val lampX = r.things.firstOrNull { it.type == "lamp" }?.x ?: 180f
    if (!paintedBackdrop(r)) oldBackdrop(r)

    for (th in r.things) if (!th.small && th.type !in WALL_ITEMS) ellipse(th.x, 199f, SHADOW[th.type] ?: 22f, 5f, Brush.radialGradient(listOf(Color.Black.copy(alpha = .3f), Color.Transparent), Offset(th.x, 199f), SHADOW[th.type] ?: 22f))
    r.people.forEachIndexed { i, p -> if (p.behind) personSprite(r, i, clearOfBar(p.x), if (p.kid) 192f else 188f) }
    for (th in r.things) if (!th.small) thingSprite(r, th)
    r.people.forEachIndexed { i, p ->
        if (!p.behind) {
            if (p.stool) stool(clearOfBar(p.x))
            ellipse(clearOfBar(p.x), 199f, if (p.kid) 14f else 20f, 3.5f, Color.Black, .22f)
            personSprite(r, i, clearOfBar(p.x), 200f)
        }
    }
    for (th in r.things) if (th.small) thingSprite(r, th)

    if (layer == 0) clueSparkle(r, clueFound, t)
    if (!mandarinFound) r.mandarin?.let { (mx, my) ->
        circle(mx, my, 6.5f, c(0xFFF2862A)); circle(mx - 2, my - 2, 2.5f, c(0xFFFFB060), .7f)
        path("M$mx ${my - 6} q4 -5 8 -2 q-4 2 -8 2Z", c(0xFF3A7A3A))
    }

    // свет лампы и виньетка
    rect(0f, 0f, ROOM_W, ROOM_H, Brush.radialGradient(0f to c(0xFFFFD890).copy(alpha = .3f), .55f to c(0xFFFFB060).copy(alpha = .05f), 1f to c(0xFF1A0A20).copy(alpha = .4f), center = Offset(lampX, 75f), radius = 290f))

    if (Art.img("room_frame") != null) {
        image("room_curtains", 0f, 0f, ROOM_W, ROOM_H, filter = tint(c(r.curtain).shade(.2f)))
        // the painted transom sits at 30% of the frame — right where faces are; lift it by squeezing the top pane
        val src = .30f * ROOM_H
        val lift = 45f
        image("room_frame", 0f, 0f, ROOM_W, ROOM_H * lift / src, Rect(0f, 0f, ROOM_W, lift))
        val k = (ROOM_H - lift) / (ROOM_H - src)
        image("room_frame", 0f, lift - src * k, ROOM_W, ROOM_H * k, Rect(0f, lift, ROOM_W, ROOM_H))
    } else {
        grain(0f, 0f, ROOM_W, ROOM_H, .1f)
        frame(r)
    }
}

/** People step aside from the window's middle bar so it doesn't cut through a face. */
private fun clearOfBar(x: Float) = if (kotlin.math.abs(x - 180f) < 22f) (if (x < 180f) 158f else 202f) else x

/** The sparkle on the clue until it's found (the only moving part of a room). */
private fun Sk.clueSparkle(r: Resident, clueFound: Boolean, t: Float) {
    if (!clueFound) r.things.firstOrNull { it.clue }?.let { th ->
        val cy = if (th.small) placed(r, th).y else 150f
        for ((i, d) in listOf(Triple(-14f, -12f, 0f), Triple(16f, -4f, .6f), Triple(-4f, 14f, 1.2f)).withIndex()) {
            val a = ((kotlin.math.sin((t - d.third) * 3.4f) + 1) / 2).coerceIn(0f, 1f)
            sparkle(th.x + d.first, cy + d.second, 5f + i, a)
        }
    }
}

/** A painted thing fitted into its tap area; drawn in code if the picture is missing. */
private fun fitBox(type: String, x: Float, y: Float): Rect {
    val box = hitBox(type, x, y)
    return when (type) {
        in Thing.SMALL -> Rect(x - 14, y - 14, x + 14, y + 14)
        "garland" -> Rect(16f, 22f, 344f, 52f)
        else -> box.copy(top = box.top + 4f, bottom = minOf(box.bottom, 200f))
    }
}

/** Where a painted thing actually lands inside its fit box (keeping the picture's aspect). */
private fun drawnRect(type: String, x: Float, y: Float): Rect {
    val box = fitBox(type, x, y)
    val a = aspect("thing_$type") ?: return box
    var w = box.width
    var h = w / a
    if (h > box.height) { h = box.height; w = h * a }
    return Rect(box.center.x - w / 2, box.bottom - h, box.center.x + w / 2, box.bottom)
}

/** How far down a painted piece of furniture its top surface is, as a share of its height. */
private val SURFACE = mapOf("table" to .36f, "desk" to .30f, "piano" to .14f, "radio" to .44f, "sewing" to .36f, "chess" to .12f, "bed" to .52f, "aquarium" to .02f, "tv" to .30f, "armchair" to .55f)

/** The centre of a small thing: lying on the furniture under it, or on the floor — never in the air. */
fun placed(r: Resident, th: Thing): Offset {
    if (!th.small) return Offset(th.x, th.y)
    val under = r.things.filter { !it.small && it.type in SURFACE }.map { it.type to drawnRect(it.type, it.x, it.y) }
        .filter { (_, d) -> th.x in (d.left + 10)..(d.right - 10) }
        .minByOrNull { (t, d) -> kotlin.math.abs(d.top + d.height * SURFACE[t]!! - th.y) }
    val surface = under?.let { (t, d) -> d.top + d.height * SURFACE[t]!! } ?: 197f
    return Offset(th.x, surface - 11f)
}

/** A painted thing fitted into its tap area; drawn in code if the picture is missing. */
private fun Sk.thingSprite(r: Resident, th: Thing) {
    val p = placed(r, th)
    if (!spriteIn("thing_${th.type}", fitBox(th.type, p.x, p.y))) thing(th.type, th.x, th.y)
}

/** A plain wooden stool under someone who sits on one. */
private fun Sk.stool(x: Float) {
    rect(x - 17f, 158f, 34f, 6f, c(0xFF8A5A34), rx = 2.5f)
    rect(x - 17f, 158f, 34f, 2f, c(0xFFB07A4A), .8f)
    stroke("M${x - 12} 163 L${x - 15} 198 M${x + 12} 163 L${x + 15} 198 M${x - 13} 182 h26", c(0xFF5A3A22), 3f)
}

private fun Sk.oldBackdrop(r: Resident) {
    val wall = c(r.wall)
    val wallD = wall.shade(-.18f)
    val wallL = wall.shade(.12f)
    rect(0f, 0f, ROOM_W, ROOM_H, Brush.verticalGradient(0f to wallD, .7f to wall, 1f to wallD, startY = 0f, endY = ROOM_H))
    var x = 0f
    while (x < ROOM_W) { rect(x, 0f, 11f, 198f, wallL, .35f); x += 26f }
    rect(0f, 198f, ROOM_W, 52f, Brush.verticalGradient(listOf(c(0xFF5A3C26), c(0xFF8A603E)), 198f, 250f))
    rect(0f, 194f, ROOM_W, 5f, c(0xFF4A3020))
    ellipse(180f, 226f, 118f, 17f, c(0xFF7A2E30))
}

/** The window we look through: white frame with a top light, folded curtains, frost in the corners, snow on the sill. */
private fun Sk.frame(r: Resident) {
    val fr = c(0xFFE4E6EC)
    path("M0 0 h360 v250 h-360Z M16 16 v218 h328 v-218Z", fr, evenOdd = true)
    path("M16 16 h328 v4 h-324 v214 h-4Z", Color.Black, .12f)
    rect(176f, 16f, 8f, 218f, fr); rect(16f, 78f, 328f, 7f, fr)
    rect(183f, 16f, 1.5f, 218f, Color.Black, .12f)
    val cur = c(r.curtain)
    val cd = cur.shade(-.3f)
    val cl = cur.shade(.18f)
    path("M16 16 h48 q-18 110 12 218 h-60Z", cur)
    for (x in listOf(24f, 36f, 48f)) stroke("M$x 16 q${-6 + x / 12} 110 ${x / 4 + 4} 218", cd, 2.5f, .55f)
    stroke("M58 16 q-16 110 12 218", cl, 2f)
    path("M344 16 h-48 q18 110 -12 218 h60Z", cur)
    for (x in listOf(336f, 324f, 312f)) stroke("M$x 16 q${6 - (360 - x) / 12} 110 ${-(360 - x) / 4 - 4} 218", cd, 2.5f, .55f)
    stroke("M302 16 q16 110 -12 218", cl, 2f)
    rect(16f, 16f, 328f, 6f, cd)
    path("M16 22 c10 2 18 6 22 14 c-6 -2 -12 0 -16 6 c0 -8 -2 -14 -6 -20Z M16 22 h26 l-26 28Z", c(0xFFE6F0FF), .55f)
    path("M344 234 c-10 -2 -20 -8 -24 -18 c8 4 16 2 20 -6 c0 10 2 18 4 24Z M344 234 h-40 l40 -40Z", c(0xFFE6F0FF), .5f)
    rect(0f, 234f, 360f, 16f, c(0xFFC9CFDA))
    path("M2 234 q30 -10 60 -6 q40 -8 80 -2 q60 -10 110 -3 q50 -8 106 2Z", Color.White)
}

fun Sk.sparkle(x: Float, y: Float, r: Float, a: Float) {
    if (a <= .02f) return
    glow(x, y, r * 2.2f, c(0xFFFFF6C0), a * .6f)
    path("M$x ${y - r} L${x + r * .25f} ${y - r * .25f} L${x + r} $y L${x + r * .25f} ${y + r * .25f} L$x ${y + r} L${x - r * .25f} ${y + r * .25f} L${x - r} $y L${x - r * .25f} ${y - r * .25f}Z", c(0xFFFFF6C0), a)
}

/** What was tapped at room point (x, y): a thing's index, -2 for the tangerine, or null. Small things win. */
fun roomHit(r: Resident, x: Float, y: Float, mandarinFound: Boolean): Int? {
    if (!mandarinFound) r.mandarin?.let { (mx, my) -> if ((mx - x) * (mx - x) + (my - y) * (my - y) < 18 * 18) return -2 }
    val order = r.things.indices.sortedBy { if (r.things[it].small) 0 else 1 }
    return order.firstOrNull { val th = r.things[it]; val p = placed(r, th); hitBox(th.type, p.x, p.y).contains(Offset(x, y)) }
}
