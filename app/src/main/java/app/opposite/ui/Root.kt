package app.opposite.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.opposite.data.Settings
import app.opposite.domain.Evening
import app.opposite.domain.Rules
import app.opposite.domain.Season
import app.opposite.store
import app.opposite.sunset
import app.opposite.ui.theme.C
import app.opposite.ui.theme.Sh
import app.opposite.ui.theme.T
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZoneId

enum class Tab { HOUSE, NOTES, TREE }

sealed interface Overlay {
    data class Room(val day: Int) : Overlay
    data object Finale : Overlay
    data object Gifts : Overlay
    data object Settings : Overlay
}

sealed interface Sheet {
    data class Task(val day: Int) : Sheet
    data class Missed(val day: Int) : Sheet
    data class Dossier(val id: String) : Sheet
    data class Wrong(val id: String) : Sheet
}

/** Everything a screen may ask of the app, so screens stay plain. */
class Acts(
    val season: ((Season) -> Season) -> Unit,
    val settings: ((Settings) -> Settings) -> Unit,
    val open: (Overlay?) -> Unit,
    val sheet: (Sheet?) -> Unit,
    val toast: (String) -> Unit,
    val tab: (Tab) -> Unit,
    val ignite: (Int) -> Unit,
)

@Composable
fun Root(settings: Settings, fixedNow: Long? = null, startTab: Tab = Tab.HOUSE, startOverlay: Overlay? = null, startSheet: Sheet? = null) {
    val context = LocalContext.current
    val season = settings.season
    if (!settings.onboarded || season == null) {
        Onboarding(settings) { change -> context.store.update(change) }
        return
    }
    var now by remember { mutableLongStateOf(fixedNow ?: System.currentTimeMillis()) }
    if (fixedNow == null) LaunchedEffect(Unit) { while (true) { delay(20_000); now = System.currentTimeMillis() } }
    val zone = ZoneId.systemDefault()
    val evening = Evening(season, now, zone, settings.sunset(zone))

    var tab by remember { mutableStateOf(startTab) }
    var overlay by remember { mutableStateOf(startOverlay) }
    var sheet by remember { mutableStateOf(startSheet) }
    var toast by remember { mutableStateOf<String?>(null) }
    var toastId by remember { mutableLongStateOf(0L) }
    val ignite = remember { Animatable(0f) }
    var igniting by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    val acts = Acts(
        season = { change -> context.store.season(change) },
        settings = { change -> context.store.update(change) },
        open = { overlay = it },
        sheet = { sheet = it },
        toast = { toast = it; toastId++ },
        tab = { tab = it },
        ignite = { d ->
            sheet = null
            overlay = null
            tab = Tab.HOUSE
            scope.launch {
                igniting = d
                ignite.snapTo(0f)
                ignite.animateTo(1f, tween(1400))
                context.store.season { Rules.light(it, d, System.currentTimeMillis(), zone) }
                igniting = 0
                delay(250)
                overlay = Overlay.Room(d)
                toast = null
            }
        },
    )
    LaunchedEffect(toastId) { if (toast != null) { delay(3300); toast = null } }

    BackHandler(sheet != null || overlay != null || tab != Tab.HOUSE) {
        when {
            sheet != null -> sheet = null
            overlay != null -> overlay = null
            else -> tab = Tab.HOUSE
        }
    }

    Box(Modifier.fillMaxSize().festiveBg()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.HOUSE -> HouseScreen(evening, settings, acts, igniting, ignite.value)
                    Tab.NOTES -> NotebookScreen(evening, acts)
                    Tab.TREE -> TreeScreen(evening, settings, acts)
                }
            }
            BottomBar(tab) { tab = it }
        }
        when (val o = overlay) {
            is Overlay.Room -> RoomScreen(evening, o.day, acts)
            Overlay.Finale -> FinaleScreen(evening, acts)
            Overlay.Gifts -> GiftsScreen(evening, acts)
            Overlay.Settings -> SettingsScreen(settings, evening, acts)
            null -> {}
        }
        Sheets(sheet, evening, acts)
        AnimatedVisibility(toast != null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Text(
                toast ?: "", style = T.Body.copy(color = C.paperInk), textAlign = TextAlign.Center,
                modifier = Modifier.statusBarsPadding().padding(top = 64.dp, start = 24.dp, end = 24.dp).widthIn(max = 380.dp)
                    .shadow(10.dp, Sh.Md).clip(Sh.Md).background(C.paper).padding(horizontal = 16.dp, vertical = 11.dp),
            )
        }
    }
}

/**
 * The tab bar as a snowy eave: a lumpy snow cap along the top, a garland of twinkling bulbs hanging
 * under it, and the chosen tab glowing like a lit window.
 */
@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    val time = rememberSeconds()
    Row(
        Modifier.fillMaxWidth().drawWithCache {
            val d = density
            val w = size.width
            val bg = Brush.verticalGradient(listOf(Color(0xFF24407A), Color(0xFF1A3062), Color(0xFF132550)))
            val r = kotlin.random.Random(7)
            // snow cap: lumps rising a little above the bar, a soft wavy underside with a few icicles
            val snow = Path().apply {
                moveTo(0f, 7 * d)
                lineTo(0f, 1 * d)
                var x = 0f
                while (x < w) {
                    val step = (28 + r.nextFloat() * 34) * d
                    quadraticTo(x + step / 2, -(2 + r.nextFloat() * 5) * d, (x + step).coerceAtMost(w), (0.5f + r.nextFloat() * 1.5f) * d)
                    x += step
                }
                lineTo(w, 7 * d)
                x = w
                while (x > 0) {
                    val step = (18 + r.nextFloat() * 26) * d
                    quadraticTo(x - step / 2, (8 + r.nextFloat() * 3) * d, (x - step).coerceAtLeast(0f), 6.5f * d)
                    x -= step
                }
                close()
            }
            val icicles = List(9) { Triple(w * (.06f + .11f * it + r.nextFloat() * .04f), (2.2f + r.nextFloat() * 1.6f) * d, (5 + r.nextFloat() * 7) * d) }
            // garland: three sags between nails under the snow
            val sags = 3
            val seg = w / sags
            val wireTop = 7.5f * d
            val sag = 9 * d
            val wire = Path().apply {
                moveTo(0f, wireTop)
                for (i in 0 until sags) quadraticTo(i * seg + seg / 2, wireTop + 2 * sag, (i + 1) * seg, wireTop)
            }
            val cols = listOf(Color(0xFFFF5A4A), Color(0xFFFFD24A), Color(0xFF5AD67A), Color(0xFF5AA8FF), Color(0xFFFF8AD8))
            val bulbs = (0 until sags * 6).map { n ->
                val tt = (n % 6 + 1) / 7f
                Triple(Offset((n / 6) * seg + seg * tt, wireTop + 2 * (1 - tt) * tt * 2 * sag), cols[n % cols.size], r.nextFloat() * 6.28f)
            }
            onDrawBehind {
                drawRect(bg)
                drawLine(C.gold.copy(alpha = .35f), Offset(0f, 7 * d), Offset(w, 7 * d), d)
                drawPath(wire, Color(0xFF0A1A12), style = Stroke(1.3f * d))
                val t = time.value
                for ((o, col, ph) in bulbs) {
                    val on = .55f + .45f * kotlin.math.sin(t * 1.7f + ph)
                    val c = Offset(o.x, o.y + 4.5f * d)
                    drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .5f * on), Color.Transparent), c, 10 * d), 10 * d, c)
                    drawRect(Color(0xFF2A2A2A), Offset(o.x - 1.4f * d, o.y), Size(2.8f * d, 2.2f * d))
                    drawOval(col.copy(alpha = .55f + .45f * on), Offset(o.x - 2.3f * d, o.y + 1.8f * d), Size(4.6f * d, 6.2f * d))
                    drawCircle(Color.White.copy(alpha = .65f * on), .9f * d, Offset(o.x - .8f * d, o.y + 3.6f * d))
                }
                drawPath(snow, Color(0xFFE9F1FF))
                drawPath(snow, Brush.verticalGradient(listOf(Color.Transparent, Color(0x337FA6E0)), 0f, 9 * d))
                for ((x, wd, ln) in icicles) {
                    drawPath(Path().apply { moveTo(x - wd, 6 * d); lineTo(x + wd, 6 * d); lineTo(x, 6 * d + ln); close() }, Brush.verticalGradient(listOf(Color(0xEEE9F1FF), Color(0x44E9F1FF)), 6 * d, 6 * d + ln))
                }
            }
        }.navigationBarsPadding().padding(top = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        for ((tb, glyph, label) in listOf(Triple(Tab.HOUSE, "⌂", t("Дом", "House")), Triple(Tab.NOTES, "✎", t("Блокнот", "Notebook")), Triple(Tab.TREE, "✦", t("Ёлка", "Tree")))) {
            val on = tb == tab
            val glow by animateFloatAsState(if (on) 1f else 0f, tween(450), label = "tab")
            val ink = lerp(C.dim, C.warm, glow)
            Column(
                Modifier.weight(1f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTab(tb) }
                    .drawBehind {
                        if (glow > 0f) {
                            val c = Offset(size.width / 2, size.height * .38f)
                            drawCircle(Brush.radialGradient(listOf(C.warm.copy(alpha = .28f * glow), C.warm.copy(alpha = .08f * glow), Color.Transparent), c, size.height * .9f), size.height * .9f, c)
                        }
                    }
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(glyph, style = T.Body.copy(fontSize = 21.sp, shadow = Shadow(C.warm.copy(alpha = .9f * glow), blurRadius = 18f)), color = ink)
                Text(label, style = T.Muted.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, shadow = Shadow(C.warm.copy(alpha = .6f * glow), blurRadius = 12f)), color = ink)
                // a little lit star under the chosen tab
                Text("✦", style = T.Muted.copy(fontSize = 9.sp, shadow = Shadow(C.warm, blurRadius = 10f)), color = C.warm.copy(alpha = glow), modifier = Modifier.padding(top = 1.dp))
            }
        }
    }
}
