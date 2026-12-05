package com.irvingguerra.litedash.feature.picoyplaca

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColombianHolidaysTest {
    @Test
    fun the2026CalendarHasTheEighteenOfficialHolidays() {
        val expected = listOf(
            1 to 1, 1 to 12, 3 to 23, 4 to 2, 4 to 3, 5 to 1, 5 to 18, 6 to 8, 6 to 15, 6 to 29,
            7 to 20, 8 to 7, 8 to 17, 10 to 12, 11 to 2, 11 to 16, 12 to 8, 12 to 25,
        ).map { (m, d) -> CivilDate(2026, m, d) }
        assertEquals(expected, ColombianHolidays.of(2026))
    }

    @Test
    fun movableHolidaysGoToTheNextMonday() {
        // 2027: Reyes cae miércoles 6 → lunes 11; Semana Santa con Pascua el 28 de marzo.
        assertTrue(ColombianHolidays.isHoliday(CivilDate(2027, 1, 11)))
        assertFalse(ColombianHolidays.isHoliday(CivilDate(2027, 1, 6)))
        assertTrue(ColombianHolidays.isHoliday(CivilDate(2027, 3, 25)))
        assertTrue(ColombianHolidays.isHoliday(CivilDate(2027, 3, 26)))
    }

    @Test
    fun civilDateKnowsWeekdaysAndParity() {
        assertEquals(1, CivilDate(2026, 12, 7).dayOfWeek) // lunes
        assertEquals(6, CivilDate(2026, 12, 5).dayOfWeek) // sábado
        assertEquals(7, CivilDate(2026, 12, 6).dayOfWeek) // domingo
        assertEquals(CivilDate(2027, 1, 1), CivilDate(2026, 12, 31).plusDays(1))
        assertEquals(CivilDate(2024, 2, 29), CivilDate(2024, 3, 1).plusDays(-1))
    }
}
