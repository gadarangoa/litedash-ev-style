// Los Diseños: un toque pone acomodo, fondo, colores, mapa, velocímetro y color del auto. Solo mueven perillas que ya
// existen; después todo se cambia como siempre (son un punto de partida, no un candado).
package com.irvingguerra.litedash

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.irvingguerra.litedash.core.ui.CardStyle
import com.irvingguerra.litedash.core.ui.MIN_OPACITY
import com.irvingguerra.litedash.feature.dashboard.PageBackground
import com.irvingguerra.litedash.feature.dashboard.PageSnapshot
import com.irvingguerra.litedash.feature.dashboard.Template
import com.irvingguerra.litedash.feature.map.MapLook
import com.irvingguerra.litedash.feature.map.MapPalettes
import com.irvingguerra.litedash.feature.map.MapStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject

/**
 * Un Diseño: lo que pone de un toque. [template] es su acomodo (con el velocímetro de su estilo y, en Ruta, el mapa de
 * fondo); [wallpaper] el fondo de litedash.dev (null = no se toca); lo demás, lo de toda la app. [carColor] solo se pone
 * si no se eligió un modelo del catálogo (ese es tu auto de verdad).
 */
@Immutable
class Design(
    /** Se guarda: va en inglés y no cambia. */
    val id: String,
    @StringRes val name: Int,
    @StringRes val tagline: Int,
    val template: Template,
    val theme: ThemeMode,
    val wallpaper: String?,
    val carColor: Color,
    val cardStyle: CardStyle = CardStyle.GLASS,
    val cardOpacity: Float = glass(0f),
    val cardColor: Color? = null,
    val accent: Color? = null,
    val mapPalette: MapPalettes = MapPalettes.FACTORY,
    /** El color (RGB) del mapa con [MapPalettes.CUSTOM]. */
    val mapColor: Int? = null,
    val mapStyle: MapStyle = MapStyle.THEME,
    val barStyle: BarStyle = BarStyle.FLOATING,
)

/** La opacidad del vidrio con el control «Cuánto se ven» en [x] (0 = puro cristal, 1 = lisa). */
private fun glass(x: Float) = MIN_OPACITY + (1f - MIN_OPACITY) * x

/**
 * El único Diseño: EV, para el Gol. El auto al centro con tarjetas lisas, sin foto de fondo, y el tema «Día y noche» con
 * los colores de Volkswagen (claro de día, azul profundo de noche).
 */
val DESIGNS = listOf(
    Design(
        "ev", R.string.design_ev, R.string.design_ev_tagline, Template.DESIGN_GRAPHITE, ThemeMode.SUN,
        wallpaper = null, carColor = Color(0xFFC9CED4), cardStyle = CardStyle.SOLID, cardOpacity = 1f,
    ),
)

/** El Diseño con que arrancan las instalaciones nuevas. */
val FACTORY_DESIGN = DESIGNS.first()

fun designOf(id: String?): Design? = DESIGNS.firstOrNull { it.id == id }

/** ¿Es la primera vez que se abre LiteDash ([sawWelcome] y [hasDock] se guardan desde el primer arranque)? */
internal fun isFreshInstall(sawWelcome: Boolean, hasDock: Boolean) = !sawWelcome && !hasDock

/** Lo de toda la app que mueve un Diseño (los colores van en ARGB; null = el de fábrica). */
@Immutable
data class DesignLook(
    val theme: ThemeMode,
    val accent: Int?,
    val cards: Int?,
    val cardStyle: CardStyle,
    val cardOpacity: Float,
    /** El aspecto del mapa ([MapLook.encode]); null = el de fábrica. */
    val mapLook: String?,
    val barStyle: BarStyle,
    val carColor: Int,
)

val Preferences.look
    get() = DesignLook(theme, accentColor?.toArgb(), cardColor?.toArgb(), cardStyle, cardOpacity, mapLook, barStyle, carColor.toArgb())

fun Preferences.put(l: DesignLook) {
    theme = l.theme
    cardStyle = l.cardStyle
    cardOpacity = l.cardOpacity
    mapLook = l.mapLook
    barStyle = l.barStyle
    if (carColor.toArgb() != l.carColor) carColor = Color(l.carColor)
}

/**
 * Lo de toda la app con este Diseño puesto sobre [now]. Del mapa solo cambia el estilo y la paleta (orientación, zoom y
 * la ruta que fluye son de uso, no de estilo); con [ownCar] (un modelo del catálogo) el auto no se toca. Con [keepSun]
 * quien usa «Día y noche» lo conserva (por luces, sensor o sol: un Diseño no debe quitárselo sin que lo note); los colores
 * del Diseño ya salen de claro u oscuro. En la bienvenida va sin [keepSun]: ahí se pone el tema del Diseño tal cual.
 */
fun Design.over(now: DesignLook, ownCar: Boolean, keepSun: Boolean = true) = now.copy(
    theme = if (keepSun && now.theme == ThemeMode.SUN) ThemeMode.SUN else theme,
    accent = accent?.toArgb(),
    cards = cardColor?.toArgb(),
    cardStyle = cardStyle,
    cardOpacity = cardOpacity,
    mapLook = MapLook.parse(now.mapLook.orEmpty()).let { it.copy(style = mapStyle, palette = mapPalette, custom = mapColor ?: it.custom) }.encode().ifEmpty { null },
    barStyle = barStyle,
    carColor = if (ownCar) now.carColor else carColor.toArgb(),
)

/** ¿Sigue todo como lo puso el Diseño? (si no, en la galería sale «con tus cambios»). */
fun Design.matches(now: DesignLook, ownCar: Boolean) = over(now, ownCar) == now

/**
 * Pone [design] en la página que se ve y lo de toda la app, de una vez. [dark] ya no decide nada (no hay fondos por
 * tema); se queda para no cambiar a quien lo llama. Desde el hilo principal.
 */
@Suppress("UNUSED_PARAMETER")
internal fun applyDesign(d: Dependencies, context: Context, scope: CoroutineScope, design: Design, dark: Boolean, keepSun: Boolean = true) {
    val prefs = d.prefs
    prefs.put(design.over(prefs.look, ownCar = !prefs.carModel.isNullOrEmpty(), keepSun))
    d.dashboard.template(design.template)
    prefs.design = design.id
}
