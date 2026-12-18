package com.irvingguerra.litedash

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.irvingguerra.litedash.core.ui.Label
import com.irvingguerra.litedash.core.ui.LocalColors
import com.irvingguerra.litedash.core.ui.MORSE_ASPECT
import com.irvingguerra.litedash.core.ui.MorseMark
import com.irvingguerra.litedash.core.ui.Typography

/** Lo que tarda [VwIntro] en aparecer completa, crédito incluido (ms). */
const val VW_INTRO_MS = 1400

/**
 * El emblema oficial de VW (res/drawable-nodpi/vw_emblem.png, negro sobre blanco) apareciendo
 * desde el fondo, y debajo el crédito a LiteDash. El emblema (0–900 ms) se aclara y crece un
 * poco; el crédito entra después (700–1400). [timeMs] (0..[VW_INTRO_MS]) se lee al dibujar.
 */
@Composable
fun VwIntro(timeMs: () -> Float, modifier: Modifier = Modifier) {
    val c = LocalColors.current
    val tint = remember(c.text) { emblemTint(c.text) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Image(
            painterResource(R.drawable.vw_emblem),
            null,
            Modifier
                .fillMaxWidth(0.26f)
                .aspectRatio(1f)
                .graphicsLayer {
                    val p = easeOut(phase(timeMs(), 0f, 900f))
                    alpha = p
                    scaleX = 0.92f + 0.08f * p
                    scaleY = scaleX
                },
            colorFilter = tint,
        )
        Row(
            Modifier
                .padding(top = 32.dp)
                .graphicsLayer { alpha = phase(timeMs(), 700f, 1400f) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MorseMark(Modifier.width(30.dp).height(30.dp / MORSE_ASPECT * 1.4f), color = c.textMuted)
            Label(stringResource(R.string.intro_powered_by), Typography.label, c.textMuted, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

/**
 * Pasa el emblema de negro sobre blanco al color del tema sobre transparente: lo oscuro queda
 * del [color] y lo blanco desaparece (el alfa sale de cuán oscuro es cada píxel).
 */
private fun emblemTint(color: Color) = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0f, 0f, 0f, 0f, color.red * 255f,
            0f, 0f, 0f, 0f, color.green * 255f,
            0f, 0f, 0f, 0f, color.blue * 255f,
            -1.15f, 0f, 0f, 0f, 265f,
        ),
    ),
)

private fun phase(t: Float, start: Float, end: Float) = ((t - start) / (end - start)).coerceIn(0f, 1f)
private fun easeOut(t: Float) = 1f - (1f - t) * (1f - t) * (1f - t)
