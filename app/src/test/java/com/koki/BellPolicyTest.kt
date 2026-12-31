package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.service.BellPolicy
import org.junit.Test

class BellPolicyTest {
    @Test
    fun disabledDoesNotPlay() {
        val d = BellPolicy.shouldPlay(false, false, false, true, 70, BellPolicy.Mode.ONCE, 0L, 1000L, 0)
        assertThat(d.play).isFalse()
    }

    @Test
    fun gamingSuppresses() {
        val d = BellPolicy.shouldPlay(true, true, false, true, 70, BellPolicy.Mode.ONCE, 0L, 1000L, 0)
        assertThat(d.play).isFalse()
    }

    @Test
    fun dndSuppresses() {
        val d = BellPolicy.shouldPlay(true, false, true, true, 70, BellPolicy.Mode.ONCE, 0L, 1000L, 0)
        assertThat(d.play).isFalse()
    }

    @Test
    fun silentModeSuppresses() {
        val d = BellPolicy.shouldPlay(true, false, false, false, 70, BellPolicy.Mode.ONCE, 0L, 1000L, 0)
        assertThat(d.play).isFalse()
    }

    @Test
    fun consolidationWindowSuppresses() {
        val d = BellPolicy.shouldPlay(true, false, false, true, 70, BellPolicy.Mode.ONCE, 1000L, 1500L, 0)
        assertThat(d.play).isFalse()
    }

    @Test
    fun playsWhenAllowed() {
        val d = BellPolicy.shouldPlay(true, false, false, true, 70, BellPolicy.Mode.ONCE, 0L, 5000L, 0)
        assertThat(d.play).isTrue()
    }

    @Test
    fun onceModeSuppressesRepeatedWithinGap() {
        val first = 1000L
        val d = BellPolicy.shouldPlay(true, false, false, true, 70, BellPolicy.Mode.ONCE, first, first + 60_000L, 0)
        assertThat(d.play).isFalse()
    }
}