package app.opposite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.opposite.domain.Season
import app.opposite.ui.theme.C
import app.opposite.ui.theme.Sh
import app.opposite.ui.theme.T
import java.time.LocalDate
import java.time.ZoneId

/**
 * When the season starts and how often a window opens: from December 1, from tonight, or from any date
 * picked in a calendar; every evening or every other evening.
 */
@Composable
fun StartChooser(today: LocalDate, initialStep: Int = 1, onStart: (from: LocalDate, step: Int) -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(initialStep) }
    val advent = Season.advent(today)

    @Composable fun lastText(from: LocalDate) = dateText(from.plusDays((Season.DAYS - 1L) * step))

    Text(t("Как часто открывать окна", "How often windows open"), style = T.Muted, modifier = Modifier.padding(top = 4.dp))
    Row(Modifier.padding(top = 6.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((v, label) in listOf(1 to t("Каждый вечер", "Every evening"), 2 to t("Через вечер", "Every other evening"))) {
            val on = step == v
            Box(
                Modifier.weight(1f).clip(Sh.Sm).background(if (on) C.warm else C.bg2).border(1.dp, if (on) C.warm else C.line, Sh.Sm)
                    .clickable { step = v }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = T.Button, color = if (on) C.onWarm else C.ink) }
        }
    }
    if (step == 2) Text(
        t("24 окна растянутся на 47 дней. Окно можно зажечь в любой из двух вечеров, пока не откроется следующее.",
            "24 windows over 47 days. A window can be lit on either of its two evenings, until the next one opens."),
        style = T.Muted, modifier = Modifier.padding(top = 6.dp),
    )

    val days = (advent.toEpochDay() - today.toEpochDay()).toInt()
    StartOption(
        t("С 1 декабря", "From December 1"),
        (if (step == 1 && (days == 0 || today.monthValue == 12)) t("Настоящий адвент: 24 вечера до Сочельника.", "A real advent: 24 evenings to Christmas Eve.")
        else if (days > 0) t("До первого окна $days ${plural(days, "день", "дня", "дней")}; пока можно спрятать подарки.", "$days days to the first window; time to hide presents.")
        else "") + t(" Последнее окно — ${lastText(advent)}.", " Last window: ${lastText(advent)}."),
    ) { onStart(advent, step) }
    StartOption(t("Сегодня", "Tonight"), t("С сегодняшнего заката. Последнее окно — ${lastText(today)}.", "From tonight's sunset. Last window: ${lastText(today)}.")) { onStart(today, step) }
    StartOption(t("Выбрать дату…", "Pick a date…"), t("Любой день: к празднику, к отпуску, к дню рождения.", "Any day: for a holiday, a trip, a birthday.")) {
        android.app.DatePickerDialog(context, { _, y, m, d -> onStart(LocalDate.of(y, m + 1, d), step) }, today.year, today.monthValue - 1, today.dayOfMonth).apply {
            datePicker.minDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.show()
    }
}

@Composable
private fun StartOption(title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(Sh.Md).background(C.card).border(1.dp, C.line, Sh.Md).clickable(onClick = onClick).padding(14.dp)) {
        Text(title, style = T.Name)
        if (sub.isNotBlank()) Text(sub, style = T.Muted, modifier = Modifier.padding(top = 2.dp))
    }
}
