@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package app.opposite.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.opposite.R

/**
 * New Year's Eve: a clear winter-evening blue (lighter than deep night), gold of tinsel, red of ribbons,
 * fir green, and cream postcards and the school notebook laid over it.
 */
object C {
    val bg = Color(0xFF1C3264)
    val bg2 = Color(0xFF24407A)
    val card = Color(0xFF2C4C8A)
    val line = Color(0xFF5674B0)
    val gold = Color(0xFFE8BE5A)
    val ink = Color(0xFFFBEFDD)
    val dim = Color(0xFFC3D0EC)
    val faint = Color(0xFF8E9FC8)
    val warm = Color(0xFFF6C65B)
    val onWarm = Color(0xFF2A1A08)
    val frost = Color(0xFFA9C8F2)
    val paper = Color(0xFFF6EEDB)
    val paperLine = Color(0xFFCDD9E6)
    val paperInk = Color(0xFF3A2F25)
    val paperMuted = Color(0xFF8B7A66)
    val red = Color(0xFFD0453B)
    val ribbon = Color(0xFFB3202C)
    val green = Color(0xFF2F7A46)
    val clue = Color(0xFFFFF4C9)
}

/** True inside a cream postcard: text styles turn dark there. */
val LocalOnPaper = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Headlines: a New Year postcard script. */
val Festive = FontFamily(Font(R.font.lobster, FontWeight.Normal))

/** Reading text: round and friendly (one variable font, several weights). */
val Nunito = FontFamily(
    Font(R.font.nunito, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.nunito, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(650))),
    Font(R.font.nunito, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
)

/** Handwriting: tasks, clues, the notebook. */
val Hand = FontFamily(Font(R.font.marck_script, FontWeight.Normal))

object Sh {
    val Lg = RoundedCornerShape(18.dp)
    val Md = RoundedCornerShape(14.dp)
    val Sm = RoundedCornerShape(10.dp)
    val Sheet = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
}

object T {
    private val paper @Composable get() = LocalOnPaper.current
    val Title @Composable get() = TextStyle(fontFamily = Festive, fontSize = 27.sp, lineHeight = 32.sp, color = if (paper) C.paperInk else C.ink)
    val Name @Composable get() = TextStyle(fontFamily = Festive, fontSize = 23.sp, lineHeight = 28.sp, color = if (paper) C.paperInk else C.ink)
    val Eyebrow @Composable get() = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = .14.em, color = if (paper) C.ribbon else C.gold)
    val Body @Composable get() = TextStyle(fontFamily = Nunito, fontSize = 15.5.sp, lineHeight = 23.sp, color = if (paper) C.paperInk else C.ink)
    val Muted @Composable get() = TextStyle(fontFamily = Nunito, fontSize = 13.sp, lineHeight = 19.sp, color = if (paper) C.paperMuted else C.dim)
    val Hand = TextStyle(fontFamily = app.opposite.ui.theme.Hand, fontSize = 21.sp, lineHeight = 27.sp, color = C.paperInk)
    val HandBig = TextStyle(fontFamily = app.opposite.ui.theme.Hand, fontSize = 26.sp, lineHeight = 31.sp, color = C.paperInk)
    val Button = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
    val Count @Composable get() = TextStyle(fontFamily = Festive, fontSize = 22.sp, color = if (paper) C.ribbon else C.warm)
}

@Composable
fun OppositeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = C.warm, onPrimary = C.onWarm, background = C.bg, surface = C.bg2, onSurface = C.ink, onBackground = C.ink, outline = C.line),
        typography = MaterialTheme.typography.copy(bodyLarge = T.Body, bodyMedium = T.Body, labelLarge = T.Button, titleLarge = T.Title),
        content = content,
    )
}
