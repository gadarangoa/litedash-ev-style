package com.irvingguerra.litedash.feature.picoyplaca

/**
 * Los festivos de Colombia, calculados sin internet: los fijos, los que pasan al lunes siguiente (Ley 51 de 1983,
 * "Ley Emiliani") y los que dependen de la Pascua. Se guarda solo el último año pedido.
 */
object ColombianHolidays {
    private var cachedYear = Int.MIN_VALUE
    private var cached: List<CivilDate> = emptyList()

    fun isHoliday(date: CivilDate) = date in of(date.year)

    /** Los festivos de [year], en orden. */
    @Synchronized
    fun of(year: Int): List<CivilDate> {
        if (year != cachedYear) {
            cached = compute(year)
            cachedYear = year
        }
        return cached
    }

    private fun compute(year: Int): List<CivilDate> {
        fun on(month: Int, day: Int) = CivilDate(year, month, day)
        // Al lunes siguiente si no cae en lunes.
        fun monday(month: Int, day: Int) = on(month, day).let { it.plusDays((8 - it.dayOfWeek) % 7) }
        val easter = easter(year)
        return listOf(
            on(1, 1), on(5, 1), on(7, 20), on(8, 7), on(12, 8), on(12, 25),
            monday(1, 6), monday(3, 19), monday(6, 29), monday(8, 15), monday(10, 12), monday(11, 1), monday(11, 11),
            // Jueves y Viernes Santo; Ascensión, Corpus Christi y Sagrado Corazón (ya caen en lunes).
            easter.plusDays(-3), easter.plusDays(-2), easter.plusDays(43), easter.plusDays(64), easter.plusDays(71),
        ).distinct().sorted()
    }

    /** Domingo de Pascua (algoritmo gregoriano anónimo, de Meeus/Jones/Butcher). */
    private fun easter(year: Int): CivilDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return CivilDate(year, month, day)
    }
}
