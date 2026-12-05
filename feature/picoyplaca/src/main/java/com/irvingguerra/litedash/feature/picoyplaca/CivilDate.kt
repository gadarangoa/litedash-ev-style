package com.irvingguerra.litedash.feature.picoyplaca

/**
 * Un día del calendario, sin hora ni zona. java.time no existe en Android 6 (y desazucararlo pesa unos 200 KB):
 * solo lo que necesita el pico y placa.
 */
data class CivilDate(val year: Int, val month: Int, val day: Int) : Comparable<CivilDate> {
    /** Días desde el 1 de enero de 1970 (algoritmo de Howard Hinnant, calendario gregoriano). */
    val epochDay: Long
        get() {
            val y = if (month <= 2) year - 1 else year
            val era = Math.floorDiv(y, 400)
            val yoe = y - era * 400
            val doy = (153 * (if (month > 2) month - 3 else month + 9) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146_097L + doe - 719_468L
        }

    /** 1 = lunes … 7 = domingo (ISO). */
    val dayOfWeek: Int get() = Math.floorMod(epochDay + 3, 7L).toInt() + 1

    fun plusDays(days: Int) = ofEpochDay(epochDay + days)

    override fun compareTo(other: CivilDate) = epochDay.compareTo(other.epochDay)

    companion object {
        fun ofEpochDay(epochDay: Long): CivilDate {
            val z = epochDay + 719_468L
            val era = Math.floorDiv(z, 146_097L)
            val doe = z - era * 146_097L
            val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val year = (yoe + era * 400).toInt() + if (month <= 2) 1 else 0
            return CivilDate(year, month, day)
        }
    }
}
