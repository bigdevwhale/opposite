package app.opposite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.opposite.domain.Evening
import app.opposite.domain.Gift
import app.opposite.domain.House
import app.opposite.domain.Rules
import app.opposite.ui.art.ROOM_H
import app.opposite.ui.art.ROOM_W
import app.opposite.ui.art.room
import app.opposite.ui.art.roomHit
import app.opposite.ui.theme.C
import app.opposite.ui.theme.Sh
import app.opposite.ui.theme.T

private sealed interface Said {
    data class Note(val text: String) : Said
    data class Clue(val text: String, val first: Boolean) : Said
    data object Mandarin : Said
}

@Composable
fun RoomScreen(evening: Evening, d: Int, acts: Acts) {
    val r = House.resident(d)
    val s = evening.season
    var said by remember(d) { mutableStateOf<Said?>(null) }
    val ru = LocalRu.current
    val clueFound = d in s.clues
    val tapThing = { hit: Int? ->
        when (hit) {
            null -> {}
            -2 -> { acts.season { Rules.findMandarin(it, d) }; said = Said.Mandarin }
            else -> {
                val th = r.things[hit]
                if (th.clue && s.clue(d) != null) {
                    val first = d !in s.clues
                    acts.season { Rules.findClue(it, d) }
                    said = Said.Clue(s.clue(d)!!.text(ru), first)
                    if (first) acts.toast(if (ru) "✎ Улика записана в блокнот" else "✎ Clue written in the notebook")
                } else said = Said.Note(th.note?.invoke(ru) ?: "…")
            }
        }
    }
    // the room fits the screen; only the words under it scroll, and only if they are long
    val below = androidx.compose.foundation.rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(said) { below.animateScrollTo(0) }
    PictureScreen(Modifier.festiveBg().statusBarsPadding().navigationBarsPadding(), belowScroll = below, top = {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("←", style = T.Title, modifier = Modifier.clip(Sh.Sm).clickable { acts.open(null) }.padding(horizontal = 10.dp, vertical = 4.dp))
            Column {
                Text(r.name.s(), style = T.Name)
                Text("${t("окно", "window")} $d · ${r.flat.s()}", style = T.Muted)
            }
        }
    }, picture = {
        LayeredPicture(ROOM_W, ROOM_H, Modifier.clip(Sh.Md), fill = false, onTap = { x, y -> tapThing(roomHit(r, x, y, d in s.rare)) }, still = { room(r, clueFound, d in s.rare, 0f, layer = 1) }, live = { t -> room(r, clueFound, d in s.rare, t, layer = 2) })
    }) {
        val bubble = said
        val isClue = bubble is Said.Clue || bubble is Said.Mandarin
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp).fillMaxWidth().heightIn(min = 54.dp).clip(Sh.Md)
                .background(if (isClue) C.clue else C.paper).then(if (isClue) Modifier.border(2.dp, C.warm, Sh.Md) else Modifier).padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            when (bubble) {
                is Said.Clue -> { Text(if (bubble.first) t("улика в блокнот", "clue for the notebook").uppercase() else t("улика", "clue").uppercase(), style = T.Eyebrow.copy(color = C.red)); Text(bubble.text, style = T.Hand) }
                Said.Mandarin -> { Text(t("находка", "a find").uppercase(), style = T.Eyebrow.copy(color = C.red)); Text(t("Мандарин! Игрушка №$d на ёлке стала «бабушкиной», с золотой посыпкой.", "A tangerine! Ornament no. $d on the tree became a “granny's” one, with gold dust."), style = T.Hand) }
                is Said.Note -> Text(bubble.text, style = T.Hand)
                null -> Text(if (s.clue(d) != null && !clueFound) t("Тапайте по вещам в комнате. Где-то блестит что-то важное.", "Tap things in the room. Something important is glinting.") else t("Тапайте по вещам в комнате.", "Tap things in the room."), style = T.Hand)
            }
        }
        Text(r.story.s(), style = T.Body, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp))
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            r.things.forEachIndexed { i, th ->
                val name = thingName(th.type, ru)
                Text(name, style = T.Muted.copy(color = C.ink), modifier = Modifier.clip(Sh.Sm).background(C.bg2).border(1.dp, C.line, Sh.Sm)
                    .clickable { tapThing(i) }.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        if (r.mandarin != null && d !in s.rare) Text(t("Говорят, в некоторых комнатах закатился мандарин…", "They say a tangerine has rolled into some of the rooms…"), style = T.Muted, modifier = Modifier.padding(horizontal = 18.dp))
        s.gifts[d]?.let { GiftCard(it, s.giftsFrom) }
        if (d == 24 && !s.over) {
            Spacer(Modifier.height(10.dp))
            WarmButton(t("Пора назвать Тайного Деда →", "Time to name the Secret Grandfather →"), Modifier.padding(horizontal = 16.dp)) { acts.open(null); acts.tab(Tab.NOTES) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun giftKind(kind: String) = when (kind) {
    "treat" -> "🍬" to t("сладкое", "treat")
    "note" -> "💌" to t("записка", "note")
    "deed" -> "✨" to t("дело", "deed")
    else -> "🎁" to t("найти", "find")
}

@Composable
private fun GiftCard(g: Gift, from: String) {
    val (icon, label) = giftKind(g.kind)
    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(Sh.Md).background(C.paper).border(1.5.dp, C.red.copy(alpha = .6f), Sh.Md)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(icon, style = T.Title)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(t("за этим окном подарок", "a present behind this window").uppercase(), style = T.Eyebrow.copy(color = C.red))
                    Text(label + if (from.isNotBlank()) " · ${t("от", "from")}: $from" else "", style = T.Muted.copy(color = C.paperMuted))
                }
            }
            Text(g.text, style = T.HandBig.copy(fontSize = 25.sp), modifier = Modifier.padding(top = 8.dp))
        }
        Box(Modifier.align(Alignment.TopEnd).padding(10.dp).clip(Sh.Sm).background(Color(0x22C8483C)).padding(horizontal = 6.dp, vertical = 2.dp)) { Text("✦", style = T.Muted.copy(color = C.red)) }
    }
}

/** What a thing in a room is called, for the row of things under the picture. */
private fun thingName(type: String, ru: Boolean): String = (mapOf(
    "lamp" to ("торшер" to "floor lamp"), "tree" to ("ёлочка" to "little tree"), "cat" to ("кот" to "cat"), "table" to ("стол" to "table"),
    "shelf" to ("полка" to "shelf"), "tv" to ("телевизор" to "TV"), "plant" to ("цветок" to "plant"), "radio" to ("радиола" to "radio"),
    "piano" to ("пианино" to "piano"), "aquarium" to ("аквариум" to "aquarium"), "sewing" to ("швейная машинка" to "sewing machine"),
    "armchair" to ("кресло" to "armchair"), "clock" to ("часы" to "clock"), "frame" to ("картина" to "picture"), "bed" to ("кровать" to "bed"),
    "gifts" to ("подарки" to "presents"), "rocket" to ("ракета" to "rocket"), "desk" to ("письменный стол" to "desk"), "chess" to ("шахматы" to "chess"),
    "easel" to ("мольберт" to "easel"), "garland" to ("гирлянда" to "garland"), "envelope" to ("конверт" to "envelope"), "mitten" to ("варежка" to "mitten"),
    "boots" to ("валенки" to "felt boots"), "parcel" to ("свёрток" to "parcel"), "key" to ("ключ" to "key"), "note" to ("записка" to "note"),
    "honey" to ("мёд" to "honey"), "coat" to ("пальто" to "coat"),
)[type] ?: (type to type)).let { if (ru) it.first else it.second }
