package com.irvingguerra.litedash

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irvingguerra.litedash.core.ui.Button
import com.irvingguerra.litedash.core.ui.Card
import com.irvingguerra.litedash.core.ui.Colors
import com.irvingguerra.litedash.core.ui.Icon
import com.irvingguerra.litedash.core.ui.Icons
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.Radius
import com.irvingguerra.litedash.core.ui.SwitchRow
import com.irvingguerra.litedash.core.ui.TextInput
import com.irvingguerra.litedash.core.ui.TilePadding
import com.irvingguerra.litedash.core.ui.Typography
import com.irvingguerra.litedash.feature.picoyplaca.CivilDate
import com.irvingguerra.litedash.feature.picoyplaca.MINUTES_PER_DAY
import com.irvingguerra.litedash.feature.picoyplaca.PicoYPlacaRules
import com.irvingguerra.litedash.feature.picoyplaca.PicoYPlacaStatus
import com.irvingguerra.litedash.feature.picoyplaca.Plate
import com.irvingguerra.litedash.feature.picoyplaca.nextRestrictedDay
import com.irvingguerra.litedash.feature.picoyplaca.picoYPlaca
import kotlinx.coroutines.delay
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import android.text.format.DateFormat as AndroidDateFormat

/** Qué tan bien le va a la placa: el color de la línea principal. */
private enum class Tone { GOOD, WARNING, DANGER, MUTED }

/** Lo que dicen la pieza y la tarjeta «Hoy» de sus ajustes. */
private data class PicoYPlacaLine(val title: String, val detail: String?, val tone: Tone)

/**
 * El pico y placa de [plate] ahora, con [rules]. Se recalcula al cambiar de minuto solo mientras se ve (nada corre con
 * la pieza fuera de pantalla) y al volver LiteDash al frente.
 */
@Composable
private fun rememberPicoYPlacaLine(rules: PicoYPlacaRules, plate: String?): PicoYPlacaLine {
    val context = LocalContext.current
    val language = currentLocale()
    val starts = rememberStarts()
    val now by produceState(Calendar.getInstance(), starts) {
        value = Calendar.getInstance()
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            value = Calendar.getInstance()
        }
    }
    val today = CivilDate(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
    val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val digit = Plate.lastDigit(plate)
    val status = picoYPlaca(rules, digit, today, minute)
    // La hora en el formato del usuario (12/24 h), como el reloj.
    val timeFormat = remember(language, starts) { AndroidDateFormat.getTimeFormat(context) }
    fun time(minuteOfDay: Int): String = timeFormat.format(
        (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
        }.time,
    )
    val dayFormat = remember(language) { SimpleDateFormat(AndroidDateFormat.getBestDateTimePattern(language, "EEEdMMM"), language) }
    val next = remember(rules, digit, today) { nextRestrictedDay(rules, digit, today) }
    val nextLine = next?.let { day ->
        val date = Calendar.getInstance().apply { set(day.year, day.month - 1, day.day) }.time
        stringResource(R.string.pico_placa_next, dayFormat.format(date))
    }
    return when (status) {
        PicoYPlacaStatus.NoPlate -> PicoYPlacaLine(stringResource(R.string.tile_pico_placa), stringResource(R.string.pico_placa_set_plate), Tone.MUTED)
        PicoYPlacaStatus.NoRuleDay -> PicoYPlacaLine(stringResource(R.string.pico_placa_no_rule_day), nextLine, Tone.GOOD)
        PicoYPlacaStatus.Holiday -> PicoYPlacaLine(stringResource(R.string.pico_placa_holiday), nextLine, Tone.GOOD)
        PicoYPlacaStatus.Allowed -> PicoYPlacaLine(stringResource(R.string.pico_placa_free_today), nextLine, Tone.GOOD)
        is PicoYPlacaStatus.Restricted -> when (status.phase) {
            PicoYPlacaStatus.Phase.BEFORE -> PicoYPlacaLine(
                stringResource(R.string.pico_placa_today_later),
                stringResource(R.string.pico_placa_hours, time(status.startMinute), time(status.endMinute)),
                Tone.WARNING,
            )
            PicoYPlacaStatus.Phase.ACTIVE -> PicoYPlacaLine(
                stringResource(R.string.pico_placa_active), stringResource(R.string.pico_placa_until, time(status.endMinute)), Tone.DANGER,
            )
            PicoYPlacaStatus.Phase.AFTER -> PicoYPlacaLine(
                stringResource(R.string.pico_placa_ended), stringResource(R.string.pico_placa_ended_at, time(status.endMinute)), Tone.GOOD,
            )
        }
    }
}

private fun Tone.color(c: Colors) = when (this) {
    Tone.GOOD -> c.good
    Tone.WARNING -> c.warning
    Tone.DANGER -> c.danger
    Tone.MUTED -> c.text
}

/** La pieza del inicio: tu placa y si hoy puedes circular. Un toque abre sus ajustes. */
@Composable
fun PicoYPlacaTile(d: Dependencies, onOpen: () -> Unit) {
    val c = LocalColors.current
    val plate = d.prefs.picoPlacaPlate
    val line = rememberPicoYPlacaLine(d.prefs.picoPlacaRules, plate)
    Card(Modifier.fillMaxSize(), onClick = onOpen) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(TilePadding), contentAlignment = Alignment.CenterStart) {
            // En una pieza angosta la placa no cabe junto al texto: solo el texto.
            val withPlate = maxWidth >= 220.dp
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (withPlate) {
                    PlateBadge(plate)
                    Box(Modifier.width(14.dp))
                }
                Column(Modifier.weight(1f)) {
                    Label(line.title, Typography.subtitle, line.tone.color(c), maxLines = 2)
                    line.detail?.let { Label(it, Typography.small, c.textMuted, maxLines = 2) }
                }
            }
        }
    }
}

/** La placa como se ve en el auto: amarilla con letras negras (particulares en Colombia); sin placa, el ícono. */
@Composable
private fun PlateBadge(plate: String?) {
    val shape = RoundedCornerShape(6.dp)
    if (plate.isNullOrEmpty()) {
        Box(Modifier.size(width = 76.dp, height = 40.dp), contentAlignment = Alignment.Center) { Icon(Icons.plate, LocalColors.current.textMuted, 36.dp) }
        return
    }
    Box(
        Modifier.widthIn(min = 76.dp).clip(shape).background(PLATE_YELLOW).border(2.dp, Color.Black, shape).padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Label(plate, Typography.subtitle.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center), Color.Black, maxLines = 1)
    }
}

private val PLATE_YELLOW = Color(0xFFFFD100)

/** Ajustes → Pico y placa: tu placa, cómo te va hoy y las reglas (editables, con la norma de Bogotá de fábrica). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PicoYPlacaSettings(d: Dependencies) {
    val c = LocalColors.current
    val prefs = d.prefs
    val plate = prefs.picoPlacaPlate.orEmpty()
    SettingsCard(stringResource(R.string.pico_placa_plate), stringResource(R.string.pico_placa_plate_help)) {
        TextInput(plate, { prefs.picoPlacaPlate = Plate.normalize(it).ifEmpty { null } }, stringResource(R.string.pico_placa_plate_hint), Modifier.fillMaxWidth())
        if (plate.isNotEmpty() && Plate.lastDigit(plate) == null) {
            Label(stringResource(R.string.pico_placa_plate_invalid), Typography.small, c.danger)
        }
    }
    if (Plate.lastDigit(plate) != null) SettingsCard(stringResource(R.string.pico_placa_today)) {
        val line = rememberPicoYPlacaLine(prefs.picoPlacaRules, plate)
        Label(line.title, Typography.subtitle, line.tone.color(c))
        line.detail?.let { Label(it, Typography.small, c.textMuted) }
    }
    val rules = prefs.picoPlacaRules
    fun edit(change: PicoYPlacaRules) {
        prefs.picoPlacaRules = change
    }
    SettingsCard(stringResource(R.string.pico_placa_rules), stringResource(R.string.pico_placa_rules_help)) {
        val context = LocalContext.current
        val timeFormat = remember { AndroidDateFormat.getTimeFormat(context) }
        fun time(minuteOfDay: Int) = timeFormat.format(
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
                set(Calendar.MINUTE, minuteOfDay % 60)
            }.time,
        )
        // Media hora por toque; el inicio siempre antes del final.
        TimeStepper(stringResource(R.string.pico_placa_start), time(rules.startMinute),
            onMinus = { if (rules.startMinute >= STEP) edit(rules.copy(startMinute = rules.startMinute - STEP)) },
            onPlus = { if (rules.startMinute + STEP < rules.endMinute) edit(rules.copy(startMinute = rules.startMinute + STEP)) },
        )
        TimeStepper(stringResource(R.string.pico_placa_end), time(rules.endMinute % MINUTES_PER_DAY),
            onMinus = { if (rules.endMinute - STEP > rules.startMinute) edit(rules.copy(endMinute = rules.endMinute - STEP)) },
            onPlus = { if (rules.endMinute + STEP <= MINUTES_PER_DAY) edit(rules.copy(endMinute = rules.endMinute + STEP)) },
        )
        Label(stringResource(R.string.pico_placa_days), Typography.body)
        val language = currentLocale()
        val weekdays = remember(language) { DateFormatSymbols.getInstance(language).shortWeekdays }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // ISO (1 = lunes) a Calendar (1 = domingo).
            for (day in 1..7) Toggle(weekdays[day % 7 + 1].trimEnd('.'), day in rules.days) { on ->
                edit(rules.copy(days = if (on) rules.days + day else rules.days - day))
            }
        }
        DigitPicker(stringResource(R.string.pico_placa_odd_digits), rules.oddDayDigits) { edit(rules.copy(oddDayDigits = it)) }
        DigitPicker(stringResource(R.string.pico_placa_even_digits), rules.evenDayDigits) { edit(rules.copy(evenDayDigits = it)) }
        SwitchRow(stringResource(R.string.pico_placa_holidays), rules.exemptOnHolidays, { edit(rules.copy(exemptOnHolidays = it)) })
        if (rules != PicoYPlacaRules.BOGOTA) Button(stringResource(R.string.pico_placa_reset), { edit(PicoYPlacaRules.BOGOTA) })
    }
}

/** Media hora por toque en el horario. */
private const val STEP = 30

@Composable
private fun TimeStepper(title: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Label(title, Typography.body, modifier = Modifier.weight(1f))
        Button("−", onMinus)
        Label(value, Typography.subtitle, maxLines = 1, modifier = Modifier.widthIn(min = 96.dp).padding(horizontal = 4.dp))
        Button("+", onPlus)
    }
}

/** Los diez dígitos, cada uno se prende o apaga. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitPicker(title: String, digits: Set<Int>, onChange: (Set<Int>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label(title, Typography.body)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (digit in listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)) Toggle(digit.toString(), digit in digits) { on ->
                onChange(if (on) digits + digit else digits - digit)
            }
        }
    }
}

/** Una pastilla que se prende o apaga (días y dígitos). */
@Composable
private fun Toggle(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(Radius.inner)
    Box(
        Modifier.widthIn(min = 52.dp).clip(shape).background(if (on) c.primary else c.surfaceHigh).clickable { onChange(!on) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, Typography.body.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal), if (on) c.onPrimary else c.textMuted, 1)
    }
}
