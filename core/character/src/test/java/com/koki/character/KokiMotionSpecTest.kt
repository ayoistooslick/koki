package com.koki.character

import org.junit.Assert.assertTrue
import org.junit.Test

class KokiMotionSpecTest {
    @Test
    fun dueStatesUseClearlyLargerJumpsThanIdle() {
        val idle = KokiMotionSpec.pose(KokiCharacterState.IDLE)
        val alert = KokiMotionSpec.pose(KokiCharacterState.ALERT)
        val urgent = KokiMotionSpec.pose(KokiCharacterState.URGENT)

        assertTrue("Alert should lift above idle", alert.lift < idle.lift)
        assertTrue("Urgent should lift further than alert", urgent.lift < alert.lift)
        assertTrue("Urgent take-off should squash more", urgent.scaleY < alert.scaleY)
    }

    @Test
    fun urgentClipPlaysFasterThanAlertAndIdle() {
        assertTrue(KokiMotionSpec.speed(KokiCharacterState.ALERT) > KokiMotionSpec.speed(KokiCharacterState.IDLE))
        assertTrue(KokiMotionSpec.speed(KokiCharacterState.URGENT) > KokiMotionSpec.speed(KokiCharacterState.ALERT))
    }
}
