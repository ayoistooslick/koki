package com.koki.service

object BellPolicy {
    enum class Mode { ONCE, EACH }

    data class Decision(
        val play: Boolean,
        val reason: String
    )

    fun shouldPlay(
        enabled: Boolean,
        gaming: Boolean,
        dndActive: Boolean,
        ringerNormal: Boolean,
        volumePercent: Int,
        mode: Mode,
        lastPlayedAt: Long,
        now: Long,
        slot: Int,
        consolidationWindowMs: Long = 1200L,
        onceGapMs: Long = 5 * 60 * 1000L
    ): Decision {
        if (!enabled) return Decision(false, "disabled")
        if (gaming) return Decision(false, "gaming")
        if (dndActive) return Decision(false, "dnd")
        if (!ringerNormal) return Decision(false, "silent")
        if (volumePercent <= 0) return Decision(false, "volume")
        if (now - lastPlayedAt < consolidationWindowMs) return Decision(false, "consolidated")
        if (mode == Mode.ONCE && lastPlayedAt > 0 && now - lastPlayedAt < onceGapMs) {
            return Decision(false, "once")
        }
        return Decision(true, "play")
    }
}