package com.koki.character

import android.content.Context
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.gltfio.Animator
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.MaterialProvider
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.tan

private const val TAG = "Koki3D"

/**
 * Process-wide Filament engine. One engine serves every Koki view (app and
 * overlay). It is intentionally not destroyed with a single view so that
 * opening and closing screens or the overlay never leaks EGL contexts.
 */
internal object KokiFilament {
    @Volatile
    private var engine: Engine? = null

    @Synchronized
    fun engineOrNull(): Engine? {
        engine?.let { return it }
        if (KokiRenderPolicy.unavailable) return null
        return try {
            Engine.create().also { engine = it }
        } catch (error: Throwable) {
            Log.e(TAG, "Filament engine unavailable; using Canvas renderer", error)
            KokiRenderPolicy.unavailable = true
            null
        }
    }

    @Volatile
    private var cachedGlb: ByteArray? = null

    fun glbBytes(context: Context): ByteArray {
        cachedGlb?.let { return it }
        val bytes = context.assets.open("models/koki.glb").use { it.readBytes() }
        cachedGlb = bytes
        return bytes
    }
}

/**
 * Renders the rigged Koki GLB into a [TextureView] with Filament.
 *
 * Why TextureView instead of the usual SurfaceView path:
 *  - TextureView is composited inside the Compose hierarchy, so the circular
 *    overlay clip, rounded card clipping and alpha blending work correctly.
 *  - The floating companion window never depends on a SurfaceView z-order
 *    punch-through, which was a source of instability in an overlay window.
 *  - The renderer only draws while its surface is attached and only at the
 *    selected quality frame rate, so an idle companion does not keep the GPU
 *    busy at the display refresh rate.
 *
 * Every failure path reports back to the composable, which switches to the
 * Canvas renderer of the same character instead of crashing.
 */
internal class KokiFilamentRenderer(
    context: Context,
    private val textureView: TextureView,
    private val onFirstFrame: () -> Unit,
    private val onUnavailable: () -> Unit
) : TextureView.SurfaceTextureListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var engine: Engine? = null
    private var materialProvider: MaterialProvider? = null
    private var assetLoader: AssetLoader? = null
    private var asset: FilamentAsset? = null
    private var animator: Animator? = null
    private var scene: Scene? = null
    private var view: View? = null
    private var renderer: Renderer? = null
    private var cameraEntity = 0
    private var camera: Camera? = null
    private val lightEntities = mutableListOf<Int>()
    private var rootTransformInstance = -1
    private var animationNames = mapOf<String, Int>()

    private var swapChain: com.google.android.filament.SwapChain? = null
    private var outputSurface: android.view.Surface? = null

    private var state: KokiCharacterState = KokiCharacterState.IDLE
    private var intensity: Float = 1f
    private var quality: KokiRenderQuality = KokiRenderQuality.BALANCED

    private var currentIndex = -1
    private var currentTime = 0f
    private var currentDuration = 1f
    private var previousIndex = -1
    private var previousTime = 0f
    private var previousDuration = 1f
    private var fadeAlpha = 1f
    private var transitionDuration = 0.28f

    // Procedural whole-body pose (shared with the Canvas renderer direction).
    private var lift = 0f
    private var tilt = 0f
    private var yaw = 0f
    private var scaleX = 1f
    private var scaleY = 1f

    private var running = false
    private var released = false
    private var announcedFirstFrame = false
    private var renderErrors = 0
    private var lastFrameNanos = 0L
    private var lastRenderNanos = 0L
    private val choreographer = Choreographer.getInstance()

    init {
        textureView.isOpaque = false
        textureView.surfaceTextureListener = this
    }

    fun update(newState: KokiCharacterState, newIntensity: Float, newQuality: KokiRenderQuality) {
        quality = newQuality
        intensity = newIntensity
        if (state != newState) {
            state = newState
            switchClip(newState)
        }
    }

    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        if (released) return
        try {
            if (engine == null) setup() else createOutput(surfaceTexture)
            resize(width, height)
            running = true
            lastRenderNanos = 0L
            lastFrameNanos = 0L
            choreographer.postFrameCallback(frameCallback)
        } catch (error: Throwable) {
            fail("Could not start the 3D renderer", error)
        }
    }

    override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        try {
            resize(width, height)
        } catch (error: Throwable) {
            fail("Could not resize the 3D renderer", error)
        }
    }

    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
        stopOutput()
        return true
    }

    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit

    private fun setup() {
        val eng = KokiFilament.engineOrNull() ?: throw IllegalStateException("Filament engine unavailable")
        engine = eng

        val bytes = KokiFilament.glbBytes(appContext)
        val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buffer.put(bytes)
        buffer.flip()

        val provider = UbershaderProvider(eng)
        materialProvider = provider
        val loader = AssetLoader(eng, provider, EntityManager.get())
        assetLoader = loader
        val loaded = loader.createAsset(buffer) ?: throw IllegalStateException("Koki model failed to load")
        asset = loaded

        val resources = ResourceLoader(eng, true)
        try {
            resources.loadResources(loaded)
        } finally {
            resources.destroy()
        }
        loaded.releaseSourceData()

        val anim = loaded.instance.animator
        animator = anim
        val names = mutableMapOf<String, Int>()
        for (index in 0 until anim.animationCount) {
            val name = anim.getAnimationName(index)
            if (!name.isNullOrBlank()) names[name] = index
        }
        animationNames = names

        val filScene = eng.createScene()
        scene = filScene
        filScene.addEntities(loaded.entities)

        val camEntity = EntityManager.get().create()
        cameraEntity = camEntity
        val cam = eng.createCamera(camEntity)
        camera = cam
        // Camera at +Z looking down -Z at the character.
        cam.setModelMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0.07f, 2.95f, 1f
            )
        )

        // Three-point stylised studio lighting: warm key, cool fill, rim.
        addDirectionalLight(0.45f, -0.42f, -0.79f, 1.0f, 0.95f, 0.88f, 68_000f)
        addDirectionalLight(-0.55f, -0.12f, -0.82f, 0.88f, 0.94f, 1.0f, 24_000f)
        addDirectionalLight(0.12f, -0.28f, 0.95f, 0.86f, 1.0f, 0.82f, 34_000f)
        addDirectionalLight(0f, 0f, -1f, 1f, 0.98f, 0.94f, 12_000f)

        val rootEntity = loaded.getEntitiesByName("root").firstOrNull() ?: loaded.root
        rootTransformInstance = eng.transformManager.getInstance(rootEntity)

        val filView = eng.createView()
        view = filView
        filView.setScene(filScene)
        filView.setCamera(cam)
        filView.setBlendMode(View.BlendMode.TRANSLUCENT)
        filView.setPostProcessingEnabled(false)
        filView.setToneMapping(View.ToneMapping.ACES)
        filView.setAntiAliasing(
            if (quality.antiAliasing) View.AntiAliasing.FXAA else View.AntiAliasing.NONE
        )
        if (quality.dynamicResolution) {
            val capScale = quality.maxResolutionScale.coerceIn(0.7f, 1f)
            filView.setDynamicResolutionOptions(
                View.DynamicResolutionOptions().apply {
                    enabled = true
                    minScale = 0.62f
                    maxScale = capScale
                    sharpness = 0.9f
                    homogeneousScaling = true
                }
            )
        }

        val filRenderer = eng.createRenderer()
        renderer = filRenderer
        filRenderer.setClearOptions(
            Renderer.ClearOptions().apply {
                clearColor = floatArrayOf(0f, 0f, 0f, 0f)
                clear = true
                discard = false
            }
        )

        switchClip(state, immediate = true)
    }

    private fun addDirectionalLight(
        dx: Float, dy: Float, dz: Float,
        r: Float, g: Float, b: Float,
        lux: Float
    ) {
        val eng = engine ?: return
        val sc = scene ?: return
        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.0001f)
        val entity = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(r, g, b)
            .intensity(lux)
            .direction(dx / len, dy / len, dz / len)
            .castShadows(false)
            .build(eng, entity)
        sc.addEntity(entity)
        lightEntities += entity
    }

    private fun createOutput(surfaceTexture: SurfaceTexture) {
        val eng = engine ?: return
        releaseOutput()
        val surface = android.view.Surface(surfaceTexture)
        outputSurface = surface
        swapChain = eng.createSwapChain(surface)
    }

    private fun stopOutput() {
        running = false
        choreographer.removeFrameCallback(frameCallback)
        releaseOutput()
    }

    private fun releaseOutput() {
        val eng = engine
        val chain = swapChain
        swapChain = null
        if (eng != null && chain != null) {
            try {
                eng.destroySwapChain(chain)
            } catch (_: Throwable) {
            }
        }
        try {
            outputSurface?.release()
        } catch (_: Throwable) {
        }
        outputSurface = null
    }

    private fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val filView = view ?: return
        filView.setViewport(Viewport(0, 0, width, height))
        val aspect = width.toDouble() / height.toDouble()
        // 35 degree vertical field of view frames the whole character with a
        // little head room for raised arms and the leaf crest.
        camera?.setProjection(35.0, aspect, 0.1, 30.0, Camera.Fov.VERTICAL)
        val halfHeight = 2.95 * tan(Math.toRadians(35.0 / 2.0))
        val halfWidth = halfHeight * aspect
        // If the host is narrower than the character's widest pose, pull back.
        if (halfWidth < 0.92) {
            val distance = 0.92 / (aspect * tan(Math.toRadians(35.0 / 2.0)))
            camera?.setModelMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f,
                    0f, 0f, 1f, 0f,
                    0f, 0.07f, distance.toFloat(), 1f
                )
            )
        } else {
            camera?.setModelMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f,
                    0f, 0f, 1f, 0f,
                    0f, 0.07f, 2.95f, 1f
                )
            )
        }
    }

    private fun switchClip(newState: KokiCharacterState, immediate: Boolean = false) {
        val anim = animator ?: return
        val requested = newState.animationName
        val index = animationNames[requested]
            ?: animationNames["idle"]
            ?: if (anim.animationCount > 0) 0 else -1
        if (index < 0) return
        if (index == currentIndex) return
        if (immediate || currentIndex < 0) {
            currentIndex = index
            currentTime = 0f
            currentDuration = anim.getAnimationDuration(index).coerceAtLeast(0.1f)
            previousIndex = -1
            fadeAlpha = 1f
        } else {
            previousIndex = currentIndex
            previousTime = currentTime
            previousDuration = currentDuration
            currentIndex = index
            currentTime = 0f
            currentDuration = anim.getAnimationDuration(index).coerceAtLeast(0.1f)
            fadeAlpha = 0f
        }
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running || released) return
            try {
                val now = System.nanoTime()
                if (lastRenderNanos != 0L && now - lastRenderNanos < quality.frameIntervalNanos) {
                    choreographer.postFrameCallback(this)
                    return
                }
                lastRenderNanos = now
                val delta = if (lastFrameNanos == 0L) {
                    0.016f
                } else {
                    ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.066f)
                }
                lastFrameNanos = frameTimeNanos
                draw(delta)
                choreographer.postFrameCallback(this)
            } catch (error: Throwable) {
                renderErrors++
                if (renderErrors >= 3) {
                    fail("3D rendering failed repeatedly", error)
                } else {
                    Log.w(TAG, "Frame failed (attempt $renderErrors)", error)
                }
            }
        }
    }

    private fun draw(delta: Float) {
        val eng = engine ?: return
        val filRenderer = renderer ?: return
        val filView = view ?: return
        val chain = swapChain ?: return
        val width = textureView.width
        val height = textureView.height
        if (width <= 0 || height <= 0) return

        // Update procedural whole-body pose with an exponential spring.
        val target = KokiMotionSpec.pose(state)
        val motion = KokiRenderPolicy.effectiveMotion(intensity, 1f)
        val smoothed = 1f - exp(-delta * 9f)
        lift += (-target.lift / 100f * 0.42f * motion - lift) * smoothed
        tilt += (target.tilt * motion - tilt) * smoothed
        yaw += (target.yaw * motion - yaw) * smoothed
        scaleX += ((1f + (target.scaleX - 1f) * motion) - scaleX) * smoothed
        scaleY += ((1f + (target.scaleY - 1f) * motion) - scaleY) * smoothed

        val anim = animator
        if (anim != null && currentIndex >= 0) {
            // Motion intensity scales speed; zero intensity keeps a slow,
            // calm idle instead of a frozen model.
            val speed = (0.25f + 0.75f * intensity.coerceIn(0f, 1f)) * KokiMotionSpec.speed(state)
            currentTime = (currentTime + delta * speed) % currentDuration
            if (previousIndex >= 0) {
                previousTime = (previousTime + delta * speed) % previousDuration.coerceAtLeast(0.1f)
                fadeAlpha += delta / transitionDuration
                if (fadeAlpha >= 1f) {
                    previousIndex = -1
                    fadeAlpha = 1f
                }
            }
            // Order required by Filament gltfio: current animation, then
            // cross-fade from the previous clip, then bone matrix update.
            anim.applyAnimation(currentIndex, currentTime)
            if (previousIndex >= 0) {
                anim.applyCrossFade(previousIndex, previousTime, fadeAlpha.coerceIn(0f, 1f))
            }
            // Apply the procedural whole-body pose before skinning so the
            // lifted/tilted pose follows the bones as well as the body.
            if (rootTransformInstance >= 0) {
                eng.transformManager.setTransform(rootTransformInstance, rootMatrix())
            }
            anim.updateBoneMatrices()
        }

        val started = filRenderer.beginFrame(chain, System.nanoTime())
        if (!started) return
        filRenderer.render(filView)
        filRenderer.endFrame()
        renderErrors = 0
        if (!announcedFirstFrame) {
            announcedFirstFrame = true
            mainHandler.post { if (!released) onFirstFrame() }
        }
    }

    private fun rootMatrix(): FloatArray {
        val tiltRad = Math.toRadians(tilt.toDouble()).toFloat()
        val yawRad = Math.toRadians(yaw.toDouble()).toFloat()
        val cz = kotlin.math.cos(tiltRad)
        val sz = kotlin.math.sin(tiltRad)
        val cy = kotlin.math.cos(yawRad)
        val sy = kotlin.math.sin(yawRad)
        val sx = scaleX
        val syS = scaleY
        val szS = scaleX
        // Column-major: M = Translate(0, lift, 0) * RotY(yaw) * RotZ(tilt) * Scale
        return floatArrayOf(
            cy * cz * sx, sz * sx, -sy * cz * sx, 0f,
            -cy * sz * syS, cz * syS, sy * sz * syS, 0f,
            sy * szS, 0f, cy * szS, 0f,
            0f, lift, 0f, 1f
        )
    }

    private fun fail(message: String, error: Throwable) {
        Log.e(TAG, message, error)
        mainHandler.post {
            if (!released) {
                onUnavailable()
                releaseInternal(markUnavailable = false)
            }
        }
    }

    fun release() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { releaseInternal(markUnavailable = false) }
        } else {
            releaseInternal(markUnavailable = false)
        }
    }

    private fun releaseInternal(markUnavailable: Boolean) {
        if (released) return
        released = true
        running = false
        try {
            choreographer.removeFrameCallback(frameCallback)
        } catch (_: Throwable) {
        }
        releaseOutput()
        val eng = engine
        if (eng != null) {
            try {
                lightEntities.forEach { eng.destroyEntity(it) }
                lightEntities.clear()
                (asset)?.let { loaded ->
                    try {
                        assetLoader?.destroyAsset(loaded)
                    } catch (_: Throwable) {
                    }
                }
                scene?.let { eng.destroyScene(it) }
                view?.let { eng.destroyView(it) }
                renderer?.let { eng.destroyRenderer(it) }
                camera?.let { cam -> cam.entity?.let { eng.destroyEntity(it) } }
                materialProvider?.destroy()
                assetLoader?.destroy()
            } catch (error: Throwable) {
                Log.w(TAG, "Error while releasing 3D resources", error)
            }
        }
        engine = null
        scene = null
        view = null
        renderer = null
        asset = null
        assetLoader = null
        materialProvider = null
        animator = null
        camera = null
        cameraEntity = 0
        rootTransformInstance = -1
        if (markUnavailable) KokiRenderPolicy.unavailable = true
    }
}
