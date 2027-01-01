package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.service.BellArbiter
import com.koki.service.BellPolicy
import org.junit.Test

class BellPolicyTest {
    private fun decide(
        enabled: Boolean = true,
        gaming: Boolean = false,
        dnd: Boolean = false,
        ringer: Boolean = true,
        volume: Int = 70,
        mode: BellPolicy.Mode = BellPolicy.Mode.ONCE,
        last: Long = 0L,
        now: Long = 1000L,
        slot: Int = 0
    ) = BellPolicy.shouldPlay(enabled, gaming, dnd, ringer, volume, mode, last, now, slot)

    @Test
    fun disabledDoesNotPlay() {
        assertThat(decide(enabled = false).play).isFalse()
        assertThat(decide(enabled = false).reason).isEqualTo("disabled")
    }

    @Test
    fun gamingSuppresses() {
        val d = decide(gaming = true)
        assertThat(d.play).isFalse()
        assertThat(d.reason).isEqualTo("gaming")
    }

    @Test
    fun dndSuppresses() {
        val d = decide(dnd = true)
        assertThat(d.play).isFalse()
        assertThat(d.reason).isEqualTo("dnd")
    }

    @Test
    fun silentModeSuppresses() {
        val d = decide(ringer = false)
        assertThat(d.play).isFalse()
        assertThat(d.reason).isEqualTo("silent")
    }

    @Test
    fun zeroVolumeSuppresses() {
        val d = decide(volume = 0)
        assertThat(d.play).isFalse()
        assertThat(d.reason).isEqualTo("volume")
    }

    @Test
    fun consolidationWindowSuppresses() {
        val d = decide(last = 1000L, now = 1500L)
        assertThat(d.play).isFalse()
        assertThat(d.reason).isEqualTo("consolidated")
    }

    @Test
    fun playsWhenAllowed() {
        val d = decide(last = 0L, now = 5000L)
        assertThat(d.play).isTrue()
        assertThat(d.reason).isEqualTo("play")
    }

    @Test
    fun onceModeSuppressesRepeatedWithinGap() {
        val first = 1000L
        val d = decide(mode = BellPolicy.Mode.ONCE, last = first, now = first + 60_000L)
        assertThat(d.play).isFalse()
        assertThat(d.reason).isEqualTo("once")
    }

    @Test
    fun onceModePlaysAgainAfterGap() {
        val first = 1000L
        val d = decide(mode = BellPolicy.Mode.ONCE, last = first, now = first + 5 * 60 * 1000L + 1)
        assertThat(d.play).isTrue()
    }

    @Test
    fun eachModePlaysAgainAfterConsolidationWindow() {
        val first = 1000L
        val d = decide(mode = BellPolicy.Mode.EACH, last = first, now = first + 2000L)
        assertThat(d.play).isTrue()
        val blocked = decide(mode = BellPolicy.Mode.EACH, last = first, now = first + 500L)
        assertThat(blocked.play).isFalse()
    }

    @Test
    fun modeFromPreferenceFallsBackToOnce() {
        assertThat(BellPolicy.modeFromPreference("each")).isEqualTo(BellPolicy.Mode.EACH)
        assertThat(BellPolicy.modeFromPreference("once")).isEqualTo(BellPolicy.Mode.ONCE)
        assertThat(BellPolicy.modeFromPreference("bogus")).isEqualTo(BellPolicy.Mode.ONCE)
    }

    @Test
    fun arbiterConsolidatesSimultaneousDueTasksIntoOneRing() {
        val arbiter = BellArbiter(consolidationWindowMs = 1200L)
        assertThat(arbiter.onDue(1L, urgent = false)).isTrue()
        assertThat(arbiter.onDue(2L, urgent = false)).isFalse()
        assertThat(arbiter.pendingCount()).isEqualTo(2)

        val decision = arbiter.decide(true, false, false, true, 70, BellPolicy.Mode.ONCE, now = 10_000L)
        assertThat(decision.play).isTrue()
        arbiter.markPlayed(10_000L)

        // A third task arriving inside the consolidation window must not ring again.
        arbiter.onDue(3L, urgent = false)
        val second = arbiter.decide(true, false, false, true, 70, BellPolicy.Mode.ONCE, now = 10_400L)
        assertThat(second.play).isFalse()
        assertThat(second.reason).isEqualTo("consolidated")
    }

    @Test
    fun arbiterCancelsWhenAllPendingTasksAreCleared() {
        val arbiter = BellArbiter()
        arbiter.onDue(1L, urgent = false)
        arbiter.onDue(2L, urgent = false)
        assertThat(arbiter.onCleared(1L)).isFalse()
        assertThat(arbiter.onCleared(2L)).isTrue()
        val decision = arbiter.decide(true, false, false, true, 70, BellPolicy.Mode.EACH, now = 10_000L)
        assertThat(decision.play).isFalse()
        assertThat(decision.reason).isEqualTo("cancelled")
    }

    @Test
    fun ringingTasksRemainActiveUntilEveryTaskIsCleared() {
        val arbiter = BellArbiter()
        arbiter.onDue(11L, urgent = false)
        arbiter.onDue(12L, urgent = true)
        arbiter.markPlayed(5_000L)

        // Playback does not acknowledge a reminder. Each task action must
        // clear its own id, and the final active task stops the alarm.
        assertThat(arbiter.pendingTaskIds()).containsExactly(11L, 12L).inOrder()
        assertThat(arbiter.onCleared(11L)).isFalse()
        assertThat(arbiter.pendingTaskIds()).containsExactly(12L)
        assertThat(arbiter.onCleared(12L)).isTrue()
        assertThat(arbiter.pendingCount()).isEqualTo(0)
    }

    @Test
    fun arbiterTracksUrgentTasks() {
        val arbiter = BellArbiter()
        arbiter.onDue(1L, urgent = false)
        assertThat(arbiter.anyUrgent()).isFalse()
        arbiter.onDue(2L, urgent = true)
        assertThat(arbiter.anyUrgent()).isTrue()
        assertThat(arbiter.pendingTaskIds()).containsExactly(1L, 2L).inOrder()
        arbiter.onCleared(2L)
        assertThat(arbiter.anyUrgent()).isFalse()
    }

    @Test
    fun arbiterHonoursSuppressionAndOncePolicy() {
        val arbiter = BellArbiter(consolidationWindowMs = 1200L, onceGapMs = 60_000L)
        arbiter.onDue(1L, urgent = false)
        assertThat(arbiter.decide(true, false, true, true, 70, BellPolicy.Mode.ONCE, 1000L).play).isFalse()
        assertThat(arbiter.decide(true, true, false, true, 70, BellPolicy.Mode.ONCE, 1000L).play).isFalse()
        assertThat(arbiter.decide(true, false, false, false, 70, BellPolicy.Mode.ONCE, 1000L).play).isFalse()
        assertThat(arbiter.decide(true, false, false, true, 70, BellPolicy.Mode.ONCE, 1000L).play).isTrue()
        arbiter.markPlayed(1000L)
        assertThat(arbiter.lastPlayedAt()).isEqualTo(1000L)
        assertThat(arbiter.decide(true, false, false, true, 70, BellPolicy.Mode.ONCE, 30_000L).play).isFalse()
        arbiter.clearPending()
        assertThat(arbiter.pendingCount()).isEqualTo(0)
    }
}
