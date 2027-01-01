package com.koki.character

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.cos
import kotlin.math.sin

private const val AVATAR_TAG = "KokiAvatar"

/**
 * Hosts the 3D Koki renderer inside Compose.
 *
 * The TextureView child is always created through [AndroidView]; until the
 * first 3D frame arrives the Canvas twin of Koki is shown, and if the GPU path
 * fails at any point the Canvas renderer takes over permanently for this
 * process. The floating companion calls the same composable with
 * [overlay] = true, so both representations share the same character model,
 * animation clips and state.
 */
class Koki3DTextureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TextureView(context, attrs) {

    private var renderer: KokiFilamentRenderer? = null
    var onUnavailable: (() -> Unit)? = null
    var onFirstFrame: (() -> Unit)? = null

    private var pendingState = KokiCharacterState.IDLE
    private var pendingIntensity = 1f
    private var pendingQuality = KokiRenderQuality.BALANCED

    fun setAvatarState(state: KokiCharacterState, intensity: Float, quality: KokiRenderQuality) {
        pendingState = state
        pendingIntensity = intensity
        pendingQuality = quality
        renderer?.update(state, intensity, quality)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ensureRenderer()
    }

    private fun ensureRenderer() {
        if (renderer != null || KokiRenderPolicy.unavailable) return
        try {
            val created = KokiFilamentRenderer(
                context = context,
                textureView = this,
                onFirstFrame = { onFirstFrame?.invoke() },
                onUnavailable = { onUnavailable?.invoke() }
            )
            created.update(pendingState, pendingIntensity, pendingQuality)
            renderer = created
            // If the surface became available before the renderer attached.
            val surface = surfaceTexture
            if (isAvailable && surface != null && width > 0 && height > 0) {
                created.onSurfaceTextureAvailable(surface, width, height)
            }
        } catch (error: Throwable) {
            Log.e("Koki3D", "Unable to create 3D host view; using Canvas renderer", error)
            KokiRenderPolicy.unavailable = true
            onUnavailable?.invoke()
        }
    }

    override fun onDetachedFromWindow() {
        renderer?.release()
        renderer = null
        super.onDetachedFromWindow()
    }
}

@Composable
fun KokiAvatar(
    state: KokiCharacterState,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    intensity: Float = 1f,
    onTap: (() -> Unit)? = null,
    prefer3D: Boolean = true,
    overlay: Boolean = false
) {
    val inspection = LocalInspectionMode.current
    val context = LocalContext.current
    val systemScale = remember(context) { KokiRenderPolicy.systemMotionScale(context) }
    val motion = KokiRenderPolicy.effectiveMotion(intensity, systemScale)

    var use3D by remember { mutableStateOf(prefer3D && !inspection && !KokiRenderPolicy.unavailable) }
    var ready by remember { mutableStateOf(false) }

    if (!use3D) {
        KokiCharacter(state, modifier, size, motion, onTap)
        return
    }

    val quality = remember(context, overlay) { KokiRenderPolicy.quality(context, overlay) }
    val tapModifier = if (onTap != null) {
        Modifier.pointerInput(onTap) { detectTapGestures(onTap = { onTap() }) }
    } else {
        Modifier
    }

    Box(
        modifier
            .size(size)
            .testTag(AVATAR_TAG)
            .semantics { contentDescription = "Koki companion, ${state.name.lowercase()}" }
            .then(tapModifier)
    ) {
        AndroidView(
            factory = { ctx ->
                Koki3DTextureView(ctx).apply {
                    onUnavailable = { use3D = false }
                    onFirstFrame = { ready = true }
                }
            },
            update = { view ->
                view.onUnavailable = { use3D = false }
                view.onFirstFrame = { ready = true }
                view.setAvatarState(state, motion, quality)
            },
            modifier = Modifier.matchParentSize()
        )
        if (ready && (state == KokiCharacterState.ALERT ||
                state == KokiCharacterState.URGENT || state == KokiCharacterState.ANGRY)) {
            // Comic action ticks sit at the edge of the viewport, keeping the
            // character's face clear while giving the 3D model the same inked
            // alert language as the Canvas fallback.
            Canvas(Modifier.matchParentSize()) {
                val canvasSize = this.size
                val centre = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                val urgent = state != KokiCharacterState.ALERT
                val inner = canvasSize.minDimension * 0.425f
                val outer = canvasSize.minDimension * if (urgent) 0.49f else 0.47f
                val count = if (urgent) 10 else 8
                for (index in 0 until count) {
                    val angle = index * (2f * Math.PI.toFloat() / count) - Math.PI.toFloat() / 2f
                    val start = Offset(
                        centre.x + cos(angle) * inner,
                        centre.y + sin(angle) * inner
                    )
                    val end = Offset(
                        centre.x + cos(angle) * outer,
                        centre.y + sin(angle) * outer
                    )
                    drawLine(
                        color = Color(0xFF25312B),
                        start = start,
                        end = end,
                        strokeWidth = canvasSize.minDimension * if (urgent) 0.026f else 0.021f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        // Seamless character while the first 3D frame is being prepared.
        if (!ready) {
            KokiCharacter(state, Modifier.matchParentSize(), size, motion, null)
        }
    }
}
