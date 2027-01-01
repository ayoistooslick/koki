package com.koki.service

/**
 * Pure bell decision logic. The companion bell is independent of the system
 * reminder notification sound: it is optional, has its own volume and
 * once/every policy, and is suppressed by silent mode, Do Not Disturb, gaming
 * mode and repeated alerts inside the consolidation window.
 */
object BellPolicy {
    enum class Mode { ONCE, EACH }

    data class Decision(
        val play: Boolean,
        val reason: String
    )

    fun modeFromPreference(value: String): Mode = if (value == "each") Mode.EACH else Mode.ONCE

    fun shouldPlay(
        enabled: Boolean,
        gaming: Boolean,
        dndActive: Boolean,
        ringerNormal: Boolean,
        volumePercent: Int,
        mode: Mode,
        lastPlayedAt: Long,
        now: Long,
        slot: Int = 0,
        consolidationWindowMs: Long = 1200L,
        onceGapMs: Long = 5 * 60 * 1000L
    ): Decision {
        if (!enabled) return Decision(false, "disabled")
        if (gaming) return Decision(false, "gaming")
        if (dndActive) return Decision(false, "dnd")
        if (!ringerNormal) return Decision(false, "silent")
        if (volumePercent <= 0) return Decision(false, "volume")
        if (lastPlayedAt > 0 && now - lastPlayedAt < consolidationWindowMs) {
            return Decision(false, "consolidated")
        }
        if (mode == Mode.ONCE && lastPlayedAt > 0 && now - lastPlayedAt < onceGapMs) {
            return Decision(false, "once")
        }
        // `slot` allows callers to group simultaneous reminders; the arbiter
        // already consolidates them, so a slot never forces an extra ring here.
        @Suppress("UNUSED_VARIABLE") val ignored = slot
        return Decision(true, "play")
    }
}

/**
 * Consolidates overlapping due alerts and cancellation into one bell decision.
 *
 * Timeline:
 *  - [onDue] collects task ids. A batch window is opened for the first event.
 *  - If every task in the batch is completed/dismissed before the window
 *    closes ([onCleared]), nothing plays.
 *  - Multiple tasks becoming due inside the same window produce one ring.
 *  - [decide] applies [BellPolicy] using the last played time.
 */
class BellArbiter(
    private val consolidationWindowMs: Long = 1200L,
    private val onceGapMs: Long = 5 * 60 * 1000L
) {
    private val pending = LinkedHashMap<Long, Boolean>()
    private var lastPlayedAt: Long = 0L

    fun onDue(taskId: Long, urgent: Boolean): Boolean {
        val wasEmpty = pending.isEmpty()
        pending[taskId] = (pending[taskId] ?: false) || urgent
        return wasEmpty
    }

    /** Returns true when no pending alert remains. */
    fun onCleared(taskId: Long): Boolean {
        pending.remove(taskId)
        return pending.isEmpty()
    }

    fun pendingTaskIds(): List<Long> = pending.keys.toList()

    fun pendingCount(): Int = pending.size

    fun anyUrgent(): Boolean = pending.values.any { it }

    fun clearPending() {
        pending.clear()
    }

    fun decide(
        enabled: Boolean,
        gaming: Boolean,
        dndActive: Boolean,
        ringerNormal: Boolean,
        volumePercent: Int,
        mode: BellPolicy.Mode,
        now: Long
    ): BellPolicy.Decision {
        if (pending.isEmpty()) return BellPolicy.Decision(false, "cancelled")
        return BellPolicy.shouldPlay(
            enabled = enabled,
            gaming = gaming,
            dndActive = dndActive,
            ringerNormal = ringerNormal,
            volumePercent = volumePercent,
            mode = mode,
            lastPlayedAt = lastPlayedAt,
            now = now,
            slot = 0,
            consolidationWindowMs = consolidationWindowMs,
            onceGapMs = onceGapMs
        )
    }

    fun markPlayed(now: Long) {
        lastPlayedAt = now
    }

    fun lastPlayedAt(): Long = lastPlayedAt

    fun reset() {
        pending.clear()
        lastPlayedAt = 0L
    }
}
