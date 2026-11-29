package app.opposite.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.opposite.ui.theme.C
import app.opposite.ui.theme.Sh
import app.opposite.ui.theme.T
import kotlinx.coroutines.delay

/**
 * Sections of one scrolling screen, one open at a time. Opening a section scrolls the screen so the
 * section starts at the top, once the neighbours have finished folding.
 */
class Folds(initial: String?, val scroll: ScrollState) {
    var open by mutableStateOf(initial)
    internal var pending by mutableStateOf<String?>(null)
    internal val tops = mutableMapOf<String, Float>()

    fun isOpen(key: String) = open == key
    fun toggle(key: String) {
        if (open == key) open = null else { open = key; pending = key }
    }
}

@Composable
fun rememberFolds(scroll: ScrollState, initial: String? = null): Folds {
    val folds = remember { Folds(initial, scroll) }
    val margin = with(LocalDensity.current) { 6.dp.toPx() }
    LaunchedEffect(folds.pending) {
        val key = folds.pending ?: return@LaunchedEffect
        delay(FOLD_MS + 40L)
        folds.tops[key]?.let { folds.scroll.animateScrollTo((it - margin).toInt().coerceAtLeast(0)) }
        folds.pending = null
    }
    return folds
}

private const val FOLD_MS = 260

/** Marks where a section starts; put it on a direct child of the scrolling column. */
fun Modifier.foldAnchor(folds: Folds, key: String): Modifier = onPlaced { folds.tops[key] = it.positionInParent().y }

/** A night-blue section: a tappable header line with a turning arrow, and the body below it. */
@Composable
fun Fold(folds: Folds, key: String, title: String, note: String, modifier: Modifier = Modifier, body: @Composable () -> Unit) {
    val open = folds.isOpen(key)
    Postcard(modifier.foldAnchor(folds, key).padding(horizontal = 16.dp, vertical = 5.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
        FoldLine(title, note, open) { folds.toggle(key) }
        AnimatedVisibility(open, enter = expandVertically(androidx.compose.animation.core.tween(FOLD_MS)) + fadeIn(), exit = shrinkVertically(androidx.compose.animation.core.tween(FOLD_MS)) + fadeOut()) {
            Column(Modifier.padding(bottom = 12.dp)) { body() }
        }
    }
}

@Composable
private fun FoldLine(title: String, note: String, open: Boolean, onClick: () -> Unit) {
    val turn by animateFloatAsState(if (open) 90f else 0f, label = "fold")
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Eyebrow(title)
            if (note.isNotEmpty()) Text(note, style = T.Muted, modifier = Modifier.padding(top = 3.dp))
        }
        Text("›", style = T.Title.copy(color = if (open) C.ribbon else C.paperMuted), modifier = Modifier.padding(start = 8.dp).rotate(turn))
    }
}
