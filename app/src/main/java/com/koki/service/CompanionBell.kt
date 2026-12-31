package com.koki.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.koki.R

class CompanionBell(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    private var loaded = false
    private var streamId: Int = 0

    fun prepare() {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(attrs).build()
        pool.setOnLoadCompleteListener { _, _, status ->
            loaded = status == 0
        }
        soundId = pool.load(context, R.raw.koki_bell, 1)
        soundPool = pool
    }

    fun play(volumePercent: Int) {
        prepare()
        val pool = soundPool ?: return
        if (!loaded) return
        // Respect silent / vibrate modes and DND.
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val filter = notificationManager.currentInterruptionFilter
        if (filter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY) return
        val streamVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
        val systemLevel = streamVolume.toFloat() / maxVolume.toFloat()
        val requested = (volumePercent.coerceIn(0, 100) / 100f)
        val volume = (systemLevel * requested).coerceIn(0f, 1f)
        if (volume <= 0f) return
        streamId = pool.play(soundId, volume, volume, 1, 0, 1.0f)
    }

    fun cancel() {
        streamId.let { id ->
            if (id != 0) soundPool?.stop(id)
        }
        streamId = 0
    }

    fun release() {
        cancel()
        soundPool?.release()
        soundPool = null
        loaded = false
    }
}