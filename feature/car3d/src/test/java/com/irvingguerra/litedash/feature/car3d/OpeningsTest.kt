package com.irvingguerra.litedash.feature.car3d

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningsTest {
    @Test
    fun nodeNamesMatchTheBlenderModel() {
        assertEquals(
            listOf("door_fl", "door_fr", "door_rl", "door_rr", "hood", "trunk"),
            Opening.entries.map { it.node },
        )
    }

    @Test
    fun demoTogglesEachPartAndClosesAll() {
        val demo = DemoOpenings()
        demo.toggle(Opening.HOOD)
        demo.toggle(Opening.DOOR_FRONT_LEFT)
        assertEquals(setOf(Opening.HOOD, Opening.DOOR_FRONT_LEFT), demo.open)
        demo.toggle(Opening.HOOD)
        assertEquals(setOf(Opening.DOOR_FRONT_LEFT), demo.open)
        demo.closeAll()
        assertTrue(demo.open.isEmpty())
    }

    @Test
    fun stepMovesTowardTargetWithoutOvershooting() {
        assertEquals(0.5f, stepOpening(0f, open = true, dtSeconds = OPENING_SECONDS / 2), 1e-5f)
        assertEquals(1f, stepOpening(0.9f, open = true, dtSeconds = 1f), 0f)
        assertEquals(0f, stepOpening(0.1f, open = false, dtSeconds = 1f), 0f)
        // Cambia de idea a medio camino: vuelve desde donde está.
        assertEquals(0.4f, stepOpening(0.5f, open = false, dtSeconds = OPENING_SECONDS / 10), 1e-5f)
        // Un reloj que retrocede no mueve nada.
        assertEquals(0.3f, stepOpening(0.3f, open = true, dtSeconds = -1f), 0f)
    }

    @Test
    fun angleEasesFromClosedToFullyOpen() {
        assertEquals(0f, openingAngle(Opening.TRUNK, 0f), 0f)
        assertEquals(Opening.TRUNK.openDegrees, openingAngle(Opening.TRUNK, 1f), 1e-4f)
        assertEquals(Opening.HOOD.openDegrees / 2, openingAngle(Opening.HOOD, 0.5f), 1e-4f)
    }

    @Test
    fun hingeKeepsThePivotInPlace() {
        // Reposo: trasladada a la bisagra (1, 2, 3). Girar no mueve el origen.
        val rest = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 1f, 2f, 3f, 1f)
        val out = hingeTransform(rest, HingeAxis.Y, 90f)
        assertArrayEquals(floatArrayOf(1f, 2f, 3f, 1f), out.copyOfRange(12, 16), 1e-5f)
        // El eje X local pasa a apuntar a -Z al girar 90° sobre Y.
        assertArrayEquals(floatArrayOf(0f, 0f, -1f, 0f), out.copyOfRange(0, 4), 1e-5f)
        assertArrayEquals(rest, hingeTransform(rest, HingeAxis.X, 0f), 1e-6f)
    }
}
