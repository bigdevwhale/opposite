package app.opposite.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import app.opposite.domain.House
import app.opposite.domain.Resident
import app.opposite.domain.WinState

/** The picture: facade_*.webp is a square 1536×1536 painting = HOUSE_W×HOUSE_H. */
const val HOUSE_W = 540f
const val HOUSE_H = 540f

/** The first painting (1024×1536, 360 wide) sits in the middle of the square one from here; windows are measured on it. */
private const val HOUSE_X = 90f

// Window glass in the painted facade, in the first painting's units (add HOUSE_X for the picture).
private val COL_X = floatArrayOf(43.9f, 105.5f, 166.0f, 226.4f, 287.6f)
private val COL_R = floatArrayOf(74.9f, 135.4f, 195.8f, 256.0f, 318.9f)
private val ROW_Y = floatArrayOf(351.3f, 284.4f, 220.1f, 156.5f, 93.9f) // floors 1..5
private val ROW_B = floatArrayOf(387.5f, 319.3f, 255.3f, 192.0f, 128.7f)

/** Window glass rectangle for a cell (floor×10 + column). */
fun winRect(cell: Int): Rect {
    val f = cell / 10 - 1
    val col = cell % 10
    return Rect(COL_X[col], ROW_Y[f], COL_R[col], ROW_B[f])
}

class FacadeLook(
    val dusk: Boolean,
    val state: (Int) -> WinState,
    val hasGift: (Int) -> Boolean = { false },
    val allLit: Boolean = false,
    /** Seconds, for the flicker of today's window and the garland. */
    val t: Float = 0f,
    /** A window being lit right now, and how far along (0..1). */
    val igniting: Int = 0,
    val ignite: Float = 0f,
    /** Draws the chalk day numbers on dark windows, when given. */
    val numbers: androidx.compose.ui.text.TextMeasurer? = null,
    /** 0 — everything; 1 — only what doesn't move (cached); 2 — only what moves, over layer 1. */
    val layer: Int = 0,
)

private val FRAME = c(0xFFE8E8EE)
private val WARM_TOP = c(0xFFFFE199)
private val WARM_BOT = c(0xFFF29B3B)

/** The five-storey house across the yard at dusk (or by day), with its 24 windows. */
fun Sk.facade(look: FacadeLook) {
    val dusk = look.dusk || look.allLit
    if (look.layer != 2) {
        if (!(if (dusk) image("facade_dusk", 0f, 0f, HOUSE_W, HOUSE_H) else image("facade_day", 0f, 0f, HOUSE_W, HOUSE_H))) {
            rect(0f, 0f, HOUSE_W, HOUSE_H, if (dusk) c(0xFF1D2B55) else c(0xFFB9C6D6))
            if (!dusk) image("facade_dusk", 0f, 0f, HOUSE_W, HOUSE_H, filter = tint(c(0xFFE8ECF4)))
        }
        group(HOUSE_X) { for (r in House.residents) windowStill(r, look, dusk) }
    }
    if (look.layer == 1) return
    group(HOUSE_X) { facadeLive(look, dusk) }
}

private fun Sk.facadeLive(look: FacadeLook, dusk: Boolean) {
    for (r in House.residents) windowLive(r, look, dusk)
    if (look.allLit) {
        stroke("M0 300 Q180 400 360 300", c(0xFF2A2A2A), 1f)
        val cols = listOf(0xFFFF6B6B, 0xFFFFD166, 0xFF6BDC8F, 0xFF6BB5FF)
        for (i in 1 until 24) {
            val t = i / 24f
            val x = 360 * t
            val y = (1 - t) * (1 - t) * 300 + 2 * (1 - t) * t * 400 + t * t * 300
            val a = .55f + .45f * kotlin.math.sin(look.t * (2.2f + (i % 4) * .4f) + i)
            glow(x, y + 4, 9f, c(cols[i % 4]), .6f * a)
            circle(x, y + 4, 3.2f, c(cols[i % 4]), .4f + .6f * a)
        }
    }
}

private fun st(r: Resident, look: FacadeLook) = if (look.allLit) WinState.LIT else look.state(r.day)

/** A window as it stands: lit room, frost on a missed one, the chalk number, a bow. */
private fun Sk.windowStill(r: Resident, look: FacadeLook, dusk: Boolean) {
    val g = winRect(r.cell)
    val d = r.day
    val st = st(r, look)
    if (st == WinState.LIT) {
        glow(g.center.x, g.center.y, 34f, c(0xFFFFCF73), .4f)
        litInside(r, g)
        mullions(g)
        return
    }
    if (st == WinState.MISSED) path("M${g.left} ${g.top} l8 0 l-8 8Z M${g.right} ${g.bottom} l-8 0 l8 -8Z", c(0xFFCFE3FF), .5f)
    if (st != WinState.TODAY && look.igniting != d) number(r, look, dusk, st)
    if (look.hasGift(d)) bow(g.right - 3, g.top + 4)
}

/** What moves: today's window flickering, a window being lit right now. */
private fun Sk.windowLive(r: Resident, look: FacadeLook, dusk: Boolean) {
    val g = winRect(r.cell)
    val d = r.day
    val st = st(r, look)
    if (st != WinState.TODAY && look.igniting != d) return
    if (st == WinState.TODAY) {
        val fl = .25f + .3f * (kotlin.math.sin(look.t * 2.4f) * .5f + .5f) + .15f * kotlin.math.sin(look.t * 7.3f)
        rect(g.left, g.top, g.width, g.height, c(0xFFFFC463), fl.coerceIn(.1f, .75f))
    }
    if (look.igniting == d) rect(g.left, g.top, g.width, g.height, Brush.verticalGradient(listOf(WARM_TOP, WARM_BOT), g.top, g.bottom), igniteAlpha(look.ignite))
    mullions(g)
    number(r, look, dusk, st)
    if (look.hasGift(d)) bow(g.right - 3, g.top + 4)
}

private fun Sk.mullions(g: Rect) =
    stroke("M${g.center.x} ${g.top} v${g.height} M${g.left} ${g.top + g.height * .3f} h${g.width}", FRAME, 1.8f, cap = androidx.compose.ui.graphics.StrokeCap.Butt)

private fun Sk.number(r: Resident, look: FacadeLook, dusk: Boolean, st: WinState) {
    val tm = look.numbers ?: return
    val g = winRect(r.cell)
    val today = st == WinState.TODAY
    val col = when { today -> c(0xFFFFD27A); st == WinState.MISSED -> c(0xFF8FA4C8); dusk -> c(0xFFE3E9F6); else -> c(0xFFFFFFFF) }
    val size = if (today) 20f else 17f
    val style = androidx.compose.ui.text.TextStyle(
        fontFamily = app.opposite.ui.theme.Hand, color = col.copy(alpha = if (today || !dusk) 1f else .92f),
        fontSize = androidx.compose.ui.unit.TextUnit(size / ds.density / ds.fontScale, androidx.compose.ui.unit.TextUnitType.Sp),
        shadow = androidx.compose.ui.graphics.Shadow(c(if (dusk) 0xFF0A1024 else 0xCC1A2236), Offset(0f, 0f), 6f),
    )
    val layout = tm.measure("${r.day}", style)
    val cx = g.center.x + 1f; val cy = g.center.y + 4f
    ds.drawText(layout, topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f))
    if (today) stroke("M${cx - 12} $cy a12,12 0 1,0 24,0 a12,12 0 1,0 -24,0", c(0xFFFFD27A), 1.3f, dash = floatArrayOf(3f, 3f))
}

/** A paper bow on the frame: there's a present behind this window. */
private fun Sk.bow(x: Float, y: Float) {
    path("M$x $y q-7 -6 -7 0 q0 5 7 0 q7 -6 7 0 q0 5 -7 0Z", c(0xFFD8484A))
    path("M$x $y l-3 7 M$x $y l3 7", c(0xFFD8484A))
    stroke("M$x $y l-3 7 M$x $y l3 7", c(0xFFD8484A), 1.6f)
    circle(x, y, 1.6f, c(0xFFA82A2A))
}

private fun igniteAlpha(p: Float): Float = when {
    p < .2f -> p / .2f * .6f
    p < .3f -> .2f
    p < .55f -> .9f
    p < .65f -> .5f
    else -> .5f + (p - .65f) / .35f * .5f
}.coerceIn(0f, 1f)

private fun Sk.litInside(r: Resident, g: Rect) {
    val d = r.day
    clip("M${g.left} ${g.top} h${g.width} v${g.height} h${-g.width}Z") {
        val roomH = g.height * 1.25f
        val roomW = roomH * ROOM_W / ROOM_H
        // the same painted room, seen small: wall, floor, and the people
        roomBackdrop(r, g.center.x - roomW / 2, g.bottom - roomH * .9f, roomW, roomH)
        val k = roomH / ROOM_H
        val floor = g.bottom - roomH * .9f + 196f * k
        val list = r.people.take(2)
        list.forEachIndexed { i, p ->
            val px = if (list.size == 1) g.center.x + (if (d % 2 == 1) 5 else -5) else g.left + g.width * (.3f + .4f * i)
            personSprite(r, r.people.indexOf(p), px, floor, k * 1.15f)
        }
        val lx = g.center.x + (d % 3 - 1) * 7
        glow(lx, g.top + 8, 16f, c(0xFFFFF2B0), .6f)
        rect(g.left, g.top, g.width, g.height, Brush.verticalGradient(listOf(WARM_TOP, WARM_BOT), g.top, g.bottom), .3f)
    }
    val cur = c(r.curtain)
    val cd = cur.shade(-.3f)
    path("M${g.left} ${g.top} h9 q-3 ${g.height / 2} 2 ${g.height} h-11Z", cur)
    stroke("M${g.left + 3} ${g.top} q-1 ${g.height / 2} 2 ${g.height} M${g.left + 6} ${g.top} q-2 ${g.height / 2} 2 ${g.height}", cd, .7f)
    path("M${g.right} ${g.top} h-9 q3 ${g.height / 2} -2 ${g.height} h11Z", cur)
    stroke("M${g.right - 3} ${g.top} q1 ${g.height / 2} -2 ${g.height} M${g.right - 6} ${g.top} q2 ${g.height / 2} -2 ${g.height}", cd, .7f)
    rect(g.left, g.top, g.width, 2f, cd)
}


/** Which window (its evening) is at facade point (x, y), with a little slack. */
fun facadeHit(x: Float, y: Float): Int? = House.residents.firstOrNull { winRect(it.cell).inflate(4f).contains(Offset(x - HOUSE_X, y)) }?.day
