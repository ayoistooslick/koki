package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.character.KokiCharacterState
import com.koki.character.KokiStateController
import org.junit.Test

class KokiStateControllerTest {
    @Test
    fun baseStateIsUsedWhenNoAlertOrTransient() {
        val c = KokiStateController()
        c.setBase(KokiCharacterState.HAPPY)
        assertThat(c.state.value).isEqualTo(KokiCharacterState.HAPPY)
    }

    @Test
    fun alertOverridesBase() {
        val c = KokiStateController()
        c.setBase(KokiCharacterState.IDLE)
        c.raiseAlert(false)
        assertThat(c.state.value).isEqualTo(KokiCharacterState.ALERT)
    }

    @Test
    fun urgentAlertState() {
        val c = KokiStateController()
        c.raiseAlert(true)
        assertThat(c.state.value).isEqualTo(KokiCharacterState.URGENT)
    }

    @Test
    fun angryAlertState() {
        val c = KokiStateController()
        c.raiseAngry()
        assertThat(c.state.value).isEqualTo(KokiCharacterState.ANGRY)
    }

    @Test
    fun transientOverridesAlert() {
        val c = KokiStateController()
        c.setBase(KokiCharacterState.IDLE)
        c.raiseAlert(true)
        c.setTransient(KokiCharacterState.DRAGGING)
        assertThat(c.state.value).isEqualTo(KokiCharacterState.DRAGGING)
    }

    @Test
    fun clearingTransientRestoresAlert() {
        val c = KokiStateController()
        c.setBase(KokiCharacterState.IDLE)
        c.raiseAlert(false)
        c.setTransient(KokiCharacterState.COMPLETED)
        c.clearTransient()
        assertThat(c.state.value).isEqualTo(KokiCharacterState.ALERT)
    }

    @Test
    fun clearingAlertRestoresBase() {
        val c = KokiStateController()
        c.setBase(KokiCharacterState.HAPPY)
        c.raiseAlert(true)
        c.clearAlert()
        assertThat(c.state.value).isEqualTo(KokiCharacterState.HAPPY)
    }
}