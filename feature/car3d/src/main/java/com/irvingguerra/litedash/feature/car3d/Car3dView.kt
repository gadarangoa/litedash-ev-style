package com.irvingguerra.litedash.feature.car3d

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.View
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.Manipulator
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** El modelo del auto, dentro de los assets de la app. */
const val CAR_MODEL_ASSET = "car3d/gol.glb"

/** Material de la carrocería en el modelo: se tiñe con el color del auto. */
private const val PAINT_MATERIAL = "paint"

private const val TAG = "Car3d"

/**
 * El auto en 3D de verdad: gira con el dedo y abre o cierra cada pieza según [openings].
 * Filament se carga la primera vez que la vista entra a la pantalla y se suelta al salir:
 * mientras no se ve no cuesta nada. [onReady] avisa cuando el modelo ya está cargado.
 */
@Composable
fun Car3dView(
    openings: OpeningsSource,
    paint: Color?,
    modifier: Modifier = Modifier,
    onReady: () -> Unit = {},
) {
    val context = LocalContext.current
    val scene = remember { CarScene() }
    val currentOpen by rememberUpdatedState(openings.open)
    var bytes by remember { mutableStateOf<ByteBuffer?>(null) }

    LaunchedEffect(Unit) {
        bytes = withContext(Dispatchers.IO) { readModel(context) }
    }

    AndroidView(
        factory = { ctx -> scene.attach(ctx) { currentOpen } },
        modifier = modifier,
    )

    LaunchedEffect(bytes, scene.viewer) {
        val b = bytes ?: return@LaunchedEffect
        if (scene.viewer == null) return@LaunchedEffect
        scene.load(b)
        onReady()
    }
    LaunchedEffect(paint, scene.loaded) { if (scene.loaded) scene.tint(paint) }

    DisposableEffect(scene) { onDispose { scene.release() } }
}

private fun readModel(context: Context): ByteBuffer? = runCatching {
    val data = context.assets.open(CAR_MODEL_ASSET).use { it.readBytes() }
    ByteBuffer.allocateDirect(data.size).order(ByteOrder.nativeOrder()).put(data).also { it.rewind() }
}.onFailure { Log.w(TAG, "No se pudo leer el modelo", it) }.getOrNull()

/** Todo lo de Filament de una vista: motor, modelo, piezas y el ciclo de cuadros. */
private class CarScene {
    var viewer by mutableStateOf<ModelViewer?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set

    private var engine: Engine? = null
    private var light: IndirectLight? = null
    private var openNow: () -> Set<Opening> = { emptySet() }
    private val parts = mutableMapOf<Opening, Part>()
    private var lastFrame = 0L
    private var running = false

    // Se guarda la entidad y no la instancia: Filament reacomoda las instancias al crear o borrar otras.
    private class Part(val entity: Int, val rest: FloatArray, var progress: Float = 0f)

    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            Choreographer.getInstance().postFrameCallback(this)
            val dt = if (lastFrame == 0L) 0f else (frameTimeNanos - lastFrame) / 1e9f
            lastFrame = frameTimeNanos
            animate(dt)
            viewer?.render(frameTimeNanos)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun attach(context: Context, open: () -> Set<Opening>): TextureView {
        Utils.init()
        openNow = open
        val texture = TextureView(context)
        val e = Engine.create().also { engine = it }
        val ui = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply { isOpaque = false }
        // Tres cuartos de frente por el lado del conductor; el auto mira hacia -Z.
        val manipulator = Manipulator.Builder()
            .targetPosition(0f, 0f, -4f)
            .orbitHomePosition(-2.1f, 1.05f, -6.15f)
            .upVector(0f, 1f, 0f)
            .zoomSpeed(0.02f)
            .build(Manipulator.Mode.ORBIT)
        val v = ModelViewer(texture, e, ui, manipulator)
        v.view.blendMode = View.BlendMode.TRANSLUCENT
        v.renderer.clearOptions = v.renderer.clearOptions.apply {
            clear = true
            setClearColor(0.0, 0.0, 0.0, 0.0)
        }
        v.scene.skybox = null
        // Luz pareja de ambiente para que las sombras no queden negras (sin mapas que descargar).
        light = IndirectLight.Builder()
            .irradiance(1, floatArrayOf(1f, 1f, 1f))
            .intensity(32_000f)
            .build(e)
            .also { v.scene.indirectLight = it }
        texture.setOnTouchListener(v)
        viewer = v
        running = true
        lastFrame = 0L
        Choreographer.getInstance().postFrameCallback(frame)
        return texture
    }

    fun load(model: ByteBuffer) {
        val v = viewer ?: return
        v.loadModelGlb(model)
        v.transformToUnitCube()
        val asset = v.asset ?: return
        val tm = v.engine.transformManager
        parts.clear()
        for (o in Opening.entries) {
            val entity = asset.getFirstEntityByName(o.node)
            if (entity == 0) {
                Log.w(TAG, "El modelo no trae la pieza ${o.node}")
                continue
            }
            parts[o] = Part(entity, tm.getTransform(tm.getInstance(entity), FloatArray(16)))
        }
        loaded = true
    }

    fun tint(color: Color?) {
        val c = color ?: return
        val instances = viewer?.asset?.instance?.materialInstances ?: return
        instances.filter { it.name == PAINT_MATERIAL }.forEach {
            it.setParameter("baseColorFactor", Colors.RgbaType.SRGB, c.red, c.green, c.blue, 1f)
        }
    }

    private val scratch = FloatArray(16)

    private fun animate(dt: Float) {
        if (parts.isEmpty()) return
        val tm = viewer?.engine?.transformManager ?: return
        val open = openNow()
        for ((o, part) in parts) {
            val next = stepOpening(part.progress, o in open, dt)
            if (next == part.progress) continue
            part.progress = next
            tm.setTransform(tm.getInstance(part.entity), hingeTransform(part.rest, o.axis, openingAngle(o, next), scratch))
        }
    }

    fun release() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frame)
        val v = viewer ?: return
        viewer = null
        loaded = false
        parts.clear()
        light?.let { v.engine.destroyIndirectLight(it) }
        light = null
        v.destroy()
    }
}
