package com.koki.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.koki.R

/**
 * Plays the optional Koki bell through SoundPool. The bell is short and
 * sharp; volume comes from the companion bell setting and is further limited
 * by the device notification stream. Silent, vibrate and Do Not Disturb
 * states suppress the sound. The first request that arrives while the sound
 * is still loading is remembered and played as soon as loading finishes.
 */
class CompanionBell(private val context: Context) {

    // Resolved lazily: the overlay service creates this helper in a field
    // initializer before Android attaches the service base context.
    private val audioManager by lazy(LazyThreadSafetyMode.NONE) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    private val notificationManager by lazy(LazyThreadSafetyMode.NONE) {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    }

    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    private var loaded = false
    private var loadFailed = false
    private var streamId: Int = 0
    private var pendingPlay = false
    private var pendingVolume = 0f

    fun prepare() {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(attrs).build()
        pool.setOnLoadCompleteListener { _, _, status ->
            loaded = status == 0
            loadFailed = status != 0
            if (loaded && pendingPlay) {
                pendingPlay = false
                startPlayback(pool, pendingVolume)
            }
        }
        soundId = pool.load(context, R.raw.koki_bell, 1)
        soundPool = pool
    }

    fun play(volumePercent: Int) {
        if (!canPlayNow()) return
        val requested = (volumePercent.coerceIn(0, 100) / 100f)
        if (requested <= 0f) return
        prepare()
        if (loadFailed) return
        if (!loaded) {
            pendingPlay = true
            pendingVolume = requested
            return
        }
        startPlayback(soundPool ?: return, requested)
    }

    private fun startPlayback(pool: SoundPool, volume: Float) {
        if (!canPlayNow() || volume <= 0f) return
        if (streamId != 0) {
            try {
                pool.stop(streamId)
            } catch (_: Throwable) {
            }
            streamId = 0
        }
        streamId = try {
            pool.play(soundId, volume, volume, 1, 0, 1.0f)
        } catch (_: Throwable) {
            0
        }
    }

    private fun canPlayNow(): Boolean {
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return false
        // INTERRUPTION_FILTER_ALL is "normal"; anything else means DND or a
        // restricted interruption policy is active.
        if (notificationManager.currentInterruptionFilter !=
            android.app.NotificationManager.INTERRUPTION_FILTER_ALL
        ) return false
        val streamVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        if (streamVolume <= 0) return false
        return true
    }

    fun cancel() {
        pendingPlay = false
        pendingVolume = 0f
        streamId.let { id ->
            if (id != 0) {
                try {
                    soundPool?.stop(id)
                } catch (_: Throwable) {
                }
            }
        }
        streamId = 0
    }

    fun release() {
        cancel()
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
        loaded = false
        loadFailed = false
        soundId = 0
    }
}
