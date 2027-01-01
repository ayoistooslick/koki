package com.koki.character

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings

/** Rendering quality tiers chosen from the device and the host surface. */
enum class KokiRenderQuality(
    val frameIntervalMs: Long,
    val antiAliasing: Boolean,
    val dynamicResolution: Boolean,
    val maxResolutionScale: Float
) {
    HIGH(16L, true, false, 1.0f),
    BALANCED(33L, true, true, 1.0f),
    LOW(42L, false, true, 0.85f);

    val frameIntervalNanos: Long get() = frameIntervalMs * 1_000_000L
}

object KokiRenderPolicy {
    /**
     * Set when this process could not create a Filament engine or renderer.
     * Every Koki avatar then uses the Canvas renderer instead of retrying a
     * failing GPU path on each recomposition.
     */
    @Volatile
    var unavailable: Boolean = false

    fun quality(context: Context, overlay: Boolean): KokiRenderQuality {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true
        if (lowRam) return KokiRenderQuality.LOW
        if (overlay) return KokiRenderQuality.BALANCED
        val totalMem = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            ActivityManager.MemoryInfo().also { info -> am?.getMemoryInfo(info) }.totalMem
        } else 0L
        return if (totalMem >= 6L * 1024L * 1024L * 1024L) KokiRenderQuality.HIGH else KokiRenderQuality.BALANCED
    }

    /** System animator duration scale. 0 means the user disabled animations. */
    fun systemMotionScale(context: Context): Float {
        return try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: Exception) {
            1f
        }
    }

    /** Effective motion factor: user setting combined with system reduced motion. */
    fun effectiveMotion(intensity: Float, systemScale: Float): Float {
        val clamped = intensity.coerceIn(0f, 1.5f)
        return if (systemScale <= 0.01f) clamped * 0.2f else clamped
    }
}
