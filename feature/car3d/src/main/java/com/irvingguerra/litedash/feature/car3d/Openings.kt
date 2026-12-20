package com.irvingguerra.litedash.feature.car3d

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Eje del modelo (glTF, Y hacia arriba) sobre el que gira una pieza en su bisagra. */
enum class HingeAxis { X, Y }

/**
 * Las piezas que abren. [node] es el nombre del nodo en `car3d/gol.glb`: el modelo de
 * Blender deja cada pieza con su origen en la bisagra, así que abrir es solo girarla.
 * [openDegrees] es el ángulo totalmente abierta (el signo dice hacia dónde).
 */
enum class Opening(val node: String, val axis: HingeAxis, val openDegrees: Float) {
    DOOR_FRONT_LEFT("door_fl", HingeAxis.Y, -62f),
    DOOR_FRONT_RIGHT("door_fr", HingeAxis.Y, 62f),
    DOOR_REAR_LEFT("door_rl", HingeAxis.Y, -62f),
    DOOR_REAR_RIGHT("door_rr", HingeAxis.Y, 62f),
    HOOD("hood", HingeAxis.X, 50f),
    TRUNK("trunk", HingeAxis.X, -70f),
}

/**
 * Puerto: de dónde sale qué piezas están abiertas. Hoy lo llena [DemoOpenings] con botones
 * en pantalla; mañana un adaptador con las señales del auto (interruptores de puerta) lo
 * implementa igual y la vista no cambia.
 */
interface OpeningsSource {
    /** Las piezas abiertas ahora. Se lee en composición: al cambiar, la vista se entera. */
    val open: Set<Opening>
}

/** Adaptador de prueba: cada botón abre o cierra su pieza. */
class DemoOpenings(initial: Set<Opening> = emptySet()) : OpeningsSource {
    override var open: Set<Opening> by mutableStateOf(initial)
        private set

    fun toggle(opening: Opening) {
        open = if (opening in open) open - opening else open + opening
    }

    fun closeAll() {
        open = emptySet()
    }
}

/** Cuánto tarda una pieza en abrir o cerrar del todo. */
const val OPENING_SECONDS = 0.9f

/**
 * Avanza el progreso (0 cerrada, 1 abierta) de una pieza [dtSeconds] hacia su meta.
 * Va a velocidad fija y no se pasa: así una pieza que cambia de idea a medio camino
 * da la vuelta desde donde está.
 */
fun stepOpening(progress: Float, open: Boolean, dtSeconds: Float): Float {
    val delta = dtSeconds.coerceAtLeast(0f) / OPENING_SECONDS
    return if (open) (progress + delta).coerceAtMost(1f) else (progress - delta).coerceAtLeast(0f)
}

/** Ángulo (grados) para un progreso: suave al arrancar y al llegar, como una bisagra con amortiguador. */
fun openingAngle(opening: Opening, progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return opening.openDegrees * t * t * (3f - 2f * t)
}

/**
 * Matriz local (columna mayor, 4×4) de la pieza girada [degrees] en su bisagra: la de
 * reposo [rest] por un giro sobre su eje. El giro va a la derecha porque el origen del
 * nodo ya está en la bisagra.
 */
fun hingeTransform(rest: FloatArray, axis: HingeAxis, degrees: Float, out: FloatArray = FloatArray(16)): FloatArray {
    val r = Math.toRadians(degrees.toDouble())
    val c = Math.cos(r).toFloat()
    val s = Math.sin(r).toFloat()
    val rot = when (axis) {
        HingeAxis.X -> floatArrayOf(1f, 0f, 0f, 0f, 0f, c, s, 0f, 0f, -s, c, 0f, 0f, 0f, 0f, 1f)
        HingeAxis.Y -> floatArrayOf(c, 0f, -s, 0f, 0f, 1f, 0f, 0f, s, 0f, c, 0f, 0f, 0f, 0f, 1f)
    }
    for (col in 0..3) for (row in 0..3) {
        var sum = 0f
        for (k in 0..3) sum += rest[k * 4 + row] * rot[col * 4 + k]
        out[col * 4 + row] = sum
    }
    return out
}
