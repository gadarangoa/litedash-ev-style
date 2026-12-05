package com.irvingguerra.litedash.feature.picoyplaca

import com.irvingguerra.litedash.feature.picoyplaca.PicoYPlacaStatus.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PicoYPlacaTest {
    private val bogota = PicoYPlacaRules.BOGOTA
    private fun dec(day: Int) = CivilDate(2026, 12, day)
    private fun at(h: Int, m: Int = 0) = h * 60 + m

    @Test
    fun oddDayLetsOneToFiveCirculate() {
        // Lunes 7 de diciembre de 2026 (Velitas): día impar, circulan 1, 2, 3, 4 y 5.
        for (digit in 1..5) assertEquals(PicoYPlacaStatus.Allowed, picoYPlaca(bogota, digit, dec(7), at(8)))
        for (digit in listOf(6, 7, 8, 9, 0)) {
            assertEquals(PicoYPlacaStatus.Restricted(Phase.ACTIVE, at(6), at(21)), picoYPlaca(bogota, digit, dec(7), at(8)))
        }
    }

    @Test
    fun evenDayLetsSixToZeroCirculate() {
        // Jueves 10 de diciembre: día par, circulan 6, 7, 8, 9 y 0.
        for (digit in listOf(6, 7, 8, 9, 0)) assertEquals(PicoYPlacaStatus.Allowed, picoYPlaca(bogota, digit, dec(10), at(8)))
        for (digit in 1..5) assertTrue(picoYPlaca(bogota, digit, dec(10), at(8)) is PicoYPlacaStatus.Restricted)
    }

    @Test
    fun restrictionOnlyRunsFromSixToNine() {
        assertEquals(Phase.BEFORE, (picoYPlaca(bogota, 6, dec(7), at(5, 59)) as PicoYPlacaStatus.Restricted).phase)
        assertEquals(Phase.ACTIVE, (picoYPlaca(bogota, 6, dec(7), at(6)) as PicoYPlacaStatus.Restricted).phase)
        assertEquals(Phase.ACTIVE, (picoYPlaca(bogota, 6, dec(7), at(20, 59)) as PicoYPlacaStatus.Restricted).phase)
        assertEquals(Phase.AFTER, (picoYPlaca(bogota, 6, dec(7), at(21)) as PicoYPlacaStatus.Restricted).phase)
    }

    @Test
    fun noRestrictionOnWeekends() {
        // Sábado 12 y domingo 13 de diciembre.
        assertEquals(PicoYPlacaStatus.NoRuleDay, picoYPlaca(bogota, 6, dec(12), at(8)))
        assertEquals(PicoYPlacaStatus.NoRuleDay, picoYPlaca(bogota, 1, dec(13), at(8)))
    }

    @Test
    fun noRestrictionOnHolidays() {
        // Martes 8 de diciembre (festivo) y viernes 25.
        assertEquals(PicoYPlacaStatus.Holiday, picoYPlaca(bogota, 6, dec(8), at(8)))
        assertEquals(PicoYPlacaStatus.Holiday, picoYPlaca(bogota, 1, dec(25), at(8)))
        // Con la regla de festivos apagada, el 8 (par) vuelve a restringir 1 a 5.
        val always = bogota.copy(exemptOnHolidays = false)
        assertTrue(picoYPlaca(always, 1, dec(8), at(8)) is PicoYPlacaStatus.Restricted)
    }

    @Test
    fun withoutPlateThereIsNoAnswer() {
        assertEquals(PicoYPlacaStatus.NoPlate, picoYPlaca(bogota, null, dec(7), at(8)))
    }

    @Test
    fun editedRulesAreFollowed() {
        val custom = bogota.copy(startMinute = at(7), endMinute = at(19), oddDayDigits = setOf(9), days = setOf(1, 2, 3, 4, 5, 6))
        assertEquals(PicoYPlacaStatus.Allowed, picoYPlaca(custom, 9, dec(7), at(8)))
        assertEquals(PicoYPlacaStatus.Restricted(Phase.BEFORE, at(7), at(19)), picoYPlaca(custom, 1, dec(7), at(6, 30)))
        // Sábado 12 (par) con el sábado en la regla: 1 a 5 no circulan.
        assertTrue(picoYPlaca(custom, 1, dec(12), at(8)) is PicoYPlacaStatus.Restricted)
    }

    @Test
    fun nextRestrictedDaySkipsWeekendsAndHolidays() {
        // Placa 1 desde el sábado 5: lunes 7 impar (circula), martes 8 festivo, miércoles 9 impar, jueves 10 par → 10.
        assertEquals(dec(10), nextRestrictedDay(bogota, 1, dec(5)))
        // Placa 6 desde el sábado 5: el lunes 7 (impar) ya le toca.
        assertEquals(dec(7), nextRestrictedDay(bogota, 6, dec(5)))
        // Cuenta desde el día siguiente: hoy lunes 7 no cuenta.
        assertEquals(dec(9), nextRestrictedDay(bogota, 6, dec(7)))
        assertNull(nextRestrictedDay(bogota, null, dec(5)))
        assertNull(nextRestrictedDay(bogota.copy(days = emptySet()), 6, dec(5)))
    }

    @Test
    fun plateUsesItsLastDigit() {
        assertEquals("ABC123", Plate.normalize(" abc-123 "))
        assertEquals(3, Plate.lastDigit("ABC123"))
        assertEquals(0, Plate.lastDigit("xyz 980"))
        assertNull(Plate.lastDigit("ABC12D"))
        assertNull(Plate.lastDigit(""))
        assertNull(Plate.lastDigit(null))
    }

    @Test
    fun rulesSurviveSavingAndFallBackWhenBroken() {
        val custom = bogota.copy(startMinute = at(7), oddDayDigits = setOf(0, 9), days = setOf(1, 6), exemptOnHolidays = false)
        assertEquals(custom, PicoYPlacaRules.decode(custom.encode()))
        assertEquals(bogota, PicoYPlacaRules.decode(bogota.encode()))
        assertEquals(bogota, PicoYPlacaRules.decode(null))
        assertEquals(bogota, PicoYPlacaRules.decode("basura"))
        // Horario al revés o fuera del día: no sirve, vuelve la norma de Bogotá.
        assertEquals(bogota, PicoYPlacaRules.decode("v1;1260;360;12345;12345;67890;1"))
        assertEquals(bogota, PicoYPlacaRules.decode("v1;360;1500;12345;12345;67890;1"))
    }

    @Test
    fun bogotaDefaultsMatchTheDecember2026Norm() {
        assertEquals(at(6), bogota.startMinute)
        assertEquals(at(21), bogota.endMinute)
        assertEquals(setOf(1, 2, 3, 4, 5), bogota.days)
        assertEquals(setOf(1, 2, 3, 4, 5), bogota.oddDayDigits)
        assertEquals(setOf(6, 7, 8, 9, 0), bogota.evenDayDigits)
        assertTrue(bogota.exemptOnHolidays)
        assertFalse(bogota.days.contains(6))
    }
}
