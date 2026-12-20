package com.irvingguerra.litedash

import androidx.compose.ui.graphics.toArgb
import com.irvingguerra.litedash.core.ui.CardStyle
import com.irvingguerra.litedash.core.ui.MIN_OPACITY
import com.irvingguerra.litedash.feature.car.CarColors
import com.irvingguerra.litedash.feature.dashboard.Template
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignsTest {
    /** Lo de alguien que ya personalizó todo antes de la versión para el Gol. */
    private val mine = DesignLook(ThemeMode.LIGHT, 0xFF30D158.toInt(), 0xFF1F4FD8.toInt(), CardStyle.GLASS, 0.8f, null, BarStyle.FULL, 0xFF123456.toInt())

    @Test
    fun onlyTheEvDesign() {
        assertEquals(listOf("ev"), DESIGNS.map { it.id })
        assertEquals("ev", FACTORY_DESIGN.id)
        val ev = FACTORY_DESIGN
        assertNull(ev.wallpaper)
        assertNull(ev.accent)
        assertNull(ev.cardColor)
        assertEquals(ThemeMode.SUN, ev.theme)
        assertEquals(Template.DESIGN_GRAPHITE, ev.template)
        assertEquals(CardStyle.SOLID, ev.cardStyle)
        assertNull(designOf("graphite"))
    }

    @Test
    fun evDropsChosenColorsAndKeepsYourCatalogCar() {
        val after = FACTORY_DESIGN.over(mine, ownCar = true, keepSun = false)
        assertEquals(ThemeMode.SUN, after.theme)
        assertNull(after.accent)
        assertNull(after.cards)
        assertEquals(CardStyle.SOLID, after.cardStyle)
        assertEquals(mine.carColor, after.carColor)
        // Sin modelo del catálogo, el auto toma el color del Diseño.
        assertEquals(CarColors[0].toArgb(), FACTORY_DESIGN.over(mine, ownCar = false).carColor)
    }

    @Test
    fun evMatchesItselfOnceApplied() {
        val start = DesignLook(ThemeMode.DARK, null, null, CardStyle.GLASS, MIN_OPACITY, null, BarStyle.FLOATING, CarColors[0].toArgb())
        val applied = FACTORY_DESIGN.over(start, ownCar = false, keepSun = false)
        assertTrue(FACTORY_DESIGN.matches(applied, ownCar = false))
    }

    @Test
    fun freshInstallOnlyTheFirstTime() {
        assertTrue(isFreshInstall(sawWelcome = false, hasDock = false))
        // Quien actualiza ya tiene alguno de los dos: no se le aplica nada.
        assertFalse(isFreshInstall(sawWelcome = true, hasDock = false))
        assertFalse(isFreshInstall(sawWelcome = false, hasDock = true))
        assertFalse(isFreshInstall(sawWelcome = true, hasDock = true))
    }
}
