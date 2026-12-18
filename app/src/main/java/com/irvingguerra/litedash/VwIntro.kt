package com.irvingguerra.litedash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.MORSE_ASPECT
import com.irvingguerra.litedash.core.ui.MorseMark
import com.irvingguerra.litedash.core.ui.Typography

/** Lo que tarda [VwIntro] en armarse, encenderse y dejar ver el crédito (ms). */
const val VW_INTRO_MS = 2600

/**
 * El emblema del auto (VW Gol) encendiéndose, y debajo el crédito a LiteDash.
 * Línea de tiempo: el aro se traza (0–700 ms), la V y la W aparecen (300–1000), un destello
 * cruza el emblema (1000–1900) mientras un halo se prende detrás, y el crédito entra (1300–1900).
 * [timeMs] (0..[VW_INTRO_MS]) se lee al dibujar, así cada cuadro no recompone.
 */
@Composable
fun VwIntro(timeMs: () -> Float, modifier: Modifier = Modifier) {
    val c = LocalColors.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        VwEmblem(timeMs, Modifier.fillMaxWidth(0.36f).aspectRatio(1f), color = c.text)
        Row(
            Modifier
                .padding(top = 28.dp)
                .graphicsLayer { alpha = phase(timeMs(), 1300f, 1900f) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MorseMark(Modifier.width(30.dp).height(30.dp / MORSE_ASPECT * 1.4f), color = c.textMuted)
            Label(stringResource(R.string.intro_powered_by), Typography.label, c.textMuted, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

/**
 * El emblema dibujado sin imágenes (100 × 100 unidades, centrado en un lienzo de 140 para que
 * el halo no se corte en el borde): un aro y, recortadas a él,
 * una V arriba y una W abajo, punta con punta. Encima, un brillo metálico fijo y el destello que
 * lo cruza; detrás, un halo suave que se prende con el destello y queda tenue.
 */
@Composable
private fun VwEmblem(timeMs: () -> Float, modifier: Modifier, color: Color) {
    // Capa propia: el destello (SrcAtop) solo pinta donde ya hay emblema.
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val t = timeMs()
        val u = size.minDimension / CANVAS_UNITS
        val center = Offset(size.width / 2f, size.height / 2f)
        // Esquina del emblema dentro del lienzo: los trazos van en unidades de 0 a 100.
        val origin = Offset(center.x - 50f * u, center.y - 50f * u)

        val appear = phase(t, 0f, 220f)
        if (appear <= 0f) return@Canvas
        // El aro se traza desde arriba, en sentido horario.
        val ring = phase(t, 0f, 700f)
        drawArc(
            color, -90f, 360f * easeOut(ring), false,
            Offset(center.x - 45f * u, center.y - 45f * u), Size(90f * u, 90f * u),
            alpha = appear, style = Stroke(5f * u, cap = StrokeCap.Butt),
        )

        // La V y la W, recortadas al aro para que sus puntas se fundan con él.
        val letters = phase(t, 300f, 1000f)
        if (letters > 0f) {
            val clip = Path().apply { addOval(Rect(center, 46f * u)) }
            val grow = 0.9f + 0.1f * easeOut(letters)
            clipPath(clip) {
                scale(grow, center) {
                    val stroke = Stroke(6f * u, join = StrokeJoin.Miter, miter = 10f)
                    drawPath(polyline(u, origin, V_POINTS), color, alpha = letters, style = stroke)
                    drawPath(polyline(u, origin, W_POINTS), color, alpha = letters, style = stroke)
                }
            }
        }

        // Brillo metálico: un poco más claro arriba y más oscuro abajo, como el plata.
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.22f))),
            blendMode = BlendMode.SrcAtop,
        )

        // El destello: una franja de luz que cruza en diagonal, de izquierda a derecha.
        val sweep = phase(t, 1000f, 1900f)
        if (sweep in 0.001f..0.999f) {
            val x = -size.width * 0.6f + size.width * 2.2f * easeInOut(sweep)
            val band = size.width * 0.28f
            drawRect(
                Brush.linearGradient(
                    0f to Color.Transparent,
                    0.5f to Color.White.copy(alpha = 0.95f),
                    1f to Color.Transparent,
                    start = Offset(x - band, 0f),
                    end = Offset(x + band, size.height * 0.55f),
                ),
                blendMode = BlendMode.SrcAtop,
            )
        }

        // Halo: crece con el destello y se queda encendido, bajito. DstOver lo pone detrás
        // del emblema, así ni el brillo ni el destello lo pintan.
        val glow = phase(t, 900f, 1500f) * (1f - 0.6f * phase(t, 1500f, 2300f))
        if (glow > 0f) {
            drawCircle(
                Brush.radialGradient(listOf(GLOW.copy(alpha = 0.55f * glow), Color.Transparent), center, 68f * u),
                68f * u,
                center,
                blendMode = BlendMode.DstOver,
            )
        }
    }
}

/** Lado del lienzo en unidades del emblema (100) más el margen del halo. */
private const val CANVAS_UNITS = 140f

/** Azul frío del halo, como una luz de tablero. */
private val GLOW = Color(0xFF8FB8FF)

// Trazos en unidades del lienzo de 100 × 100 (se salen del aro a propósito: se recortan).
private val V_POINTS = floatArrayOf(28f, -2f, 50f, 50f, 72f, -2f)
private val W_POINTS = floatArrayOf(3f, 22f, 30f, 84f, 50f, 68f, 70f, 84f, 97f, 22f)

private fun polyline(u: Float, origin: Offset, points: FloatArray) = Path().apply {
    moveTo(origin.x + points[0] * u, origin.y + points[1] * u)
    for (i in 2 until points.size step 2) lineTo(origin.x + points[i] * u, origin.y + points[i + 1] * u)
}

private fun phase(t: Float, start: Float, end: Float) = ((t - start) / (end - start)).coerceIn(0f, 1f)
private fun easeOut(t: Float) = 1f - (1f - t) * (1f - t) * (1f - t)
private fun easeInOut(t: Float) = if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f
