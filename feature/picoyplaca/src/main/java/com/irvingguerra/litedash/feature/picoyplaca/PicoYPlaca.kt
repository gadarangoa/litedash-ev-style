package com.irvingguerra.litedash.feature.picoyplaca

/**
 * Las reglas del pico y placa para vehículos particulares, editables en Ajustes. [days]: 1 = lunes … 7 = domingo.
 * [oddDayDigits] y [evenDayDigits]: los últimos dígitos de placa que SÍ pueden circular en un día impar o par del mes.
 */
data class PicoYPlacaRules(
    val startMinute: Int = 6 * 60,
    val endMinute: Int = 21 * 60,
    val days: Set<Int> = setOf(1, 2, 3, 4, 5),
    val oddDayDigits: Set<Int> = setOf(1, 2, 3, 4, 5),
    val evenDayDigits: Set<Int> = setOf(6, 7, 8, 9, 0),
    val exemptOnHolidays: Boolean = true,
) {
    /** Para guardarlas en una preferencia: "v1;inicio;fin;días;impares;pares;festivos". */
    fun encode() = listOf(
        VERSION, startMinute, endMinute, days.joined(), oddDayDigits.joined(), evenDayDigits.joined(), if (exemptOnHolidays) 1 else 0,
    ).joinToString(";")

    companion object {
        private const val VERSION = "v1"

        /** Bogotá, particulares, diciembre de 2026: lunes a viernes de 6:00 a 21:00, sin festivos. */
        val BOGOTA = PicoYPlacaRules()

        /** Lo guardado; sin guardar o dañado, la norma de Bogotá. */
        fun decode(stored: String?): PicoYPlacaRules {
            val parts = stored?.split(";") ?: return BOGOTA
            if (parts.size != 7 || parts[0] != VERSION) return BOGOTA
            val start = parts[1].toIntOrNull() ?: return BOGOTA
            val end = parts[2].toIntOrNull() ?: return BOGOTA
            if (start !in 0 until MINUTES_PER_DAY || end !in 1..MINUTES_PER_DAY || start >= end) return BOGOTA
            val days = parts[3].digits(1..7) ?: return BOGOTA
            val odd = parts[4].digits(0..9) ?: return BOGOTA
            val even = parts[5].digits(0..9) ?: return BOGOTA
            val holidays = when (parts[6]) {
                "1" -> true
                "0" -> false
                else -> return BOGOTA
            }
            return PicoYPlacaRules(start, end, days, odd, even, holidays)
        }

        private fun Set<Int>.joined() = sorted().joinToString("")

        private fun String.digits(range: IntRange): Set<Int>? =
            map { it.digitToIntOrNull()?.takeIf { d -> d in range } ?: return null }.toSet()
    }
}

const val MINUTES_PER_DAY = 24 * 60

/** Cómo le va a una placa en un momento dado. */
sealed interface PicoYPlacaStatus {
    /** Sin placa (o una que no termina en número): no hay nada que decir. */
    data object NoPlate : PicoYPlacaStatus

    /** El día no está en la regla (fin de semana, con la norma de Bogotá). */
    data object NoRuleDay : PicoYPlacaStatus

    /** Festivo y la regla no aplica en festivos. */
    data object Holiday : PicoYPlacaStatus

    /** Día con medida, pero esta placa sí circula. */
    data object Allowed : PicoYPlacaStatus

    /** Hoy esta placa no circula de [startMinute] a [endMinute]; [phase] dice si aún no empieza, rige o ya pasó. */
    data class Restricted(val phase: Phase, val startMinute: Int, val endMinute: Int) : PicoYPlacaStatus

    enum class Phase { BEFORE, ACTIVE, AFTER }
}

/** El pico y placa de la placa terminada en [digit] el [date] a los [minuteOfDay] minutos (0 = medianoche). */
fun picoYPlaca(rules: PicoYPlacaRules, digit: Int?, date: CivilDate, minuteOfDay: Int): PicoYPlacaStatus {
    if (digit == null) return PicoYPlacaStatus.NoPlate
    if (date.dayOfWeek !in rules.days) return PicoYPlacaStatus.NoRuleDay
    if (rules.exemptOnHolidays && ColombianHolidays.isHoliday(date)) return PicoYPlacaStatus.Holiday
    val allowed = if (date.day % 2 == 1) rules.oddDayDigits else rules.evenDayDigits
    if (digit in allowed) return PicoYPlacaStatus.Allowed
    val phase = when {
        minuteOfDay < rules.startMinute -> PicoYPlacaStatus.Phase.BEFORE
        minuteOfDay < rules.endMinute -> PicoYPlacaStatus.Phase.ACTIVE
        else -> PicoYPlacaStatus.Phase.AFTER
    }
    return PicoYPlacaStatus.Restricted(phase, rules.startMinute, rules.endMinute)
}

/** El próximo día (después de [from]) en que la placa terminada en [digit] no circula; null si no hay en [maxDays]. */
fun nextRestrictedDay(rules: PicoYPlacaRules, digit: Int?, from: CivilDate, maxDays: Int = 31): CivilDate? {
    if (digit == null) return null
    return (1..maxDays).asSequence().map { from.plusDays(it) }
        .firstOrNull { picoYPlaca(rules, digit, it, 0) is PicoYPlacaStatus.Restricted }
}

/** La placa como la escribe el usuario. */
object Plate {
    /** En mayúsculas, sin espacios ni guiones, como mucho 7 caracteres. */
    fun normalize(raw: String) = raw.uppercase().filter { it.isLetterOrDigit() }.take(7)

    /** El último dígito, que es el que cuenta; null si no hay placa o no termina en número. */
    fun lastDigit(plate: String?): Int? = plate?.let(::normalize)?.lastOrNull()?.digitToIntOrNull()
}
