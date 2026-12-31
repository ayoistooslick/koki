package com.koki.character

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared, testable character state controller.
 *
 * Both the main application and the floating companion use one controller
 * instance, so an overdue task moves both into the angry/urgent state together.
 *
 * Priority: transient action state (dragging, completed) > alert state (due
 * task) > base state (derived from the task list).
 */
class KokiStateController {
    private val _base = MutableStateFlow(KokiCharacterState.IDLE)
    private val _alert = MutableStateFlow<KokiCharacterState?>(null)
    private val _transient = MutableStateFlow<KokiCharacterState?>(null)
    private val _state = MutableStateFlow(KokiCharacterState.IDLE)

    val base: StateFlow<KokiCharacterState> = _base.asStateFlow()
    val alert: StateFlow<KokiCharacterState?> = _alert.asStateFlow()
    val transient: StateFlow<KokiCharacterState?> = _transient.asStateFlow()
    val state: StateFlow<KokiCharacterState> = _state.asStateFlow()

    fun setBase(state: KokiCharacterState) {
        _base.value = state
        recompute()
    }

    fun raiseAlert(urgent: Boolean) {
        _alert.value = if (urgent) KokiCharacterState.URGENT else KokiCharacterState.ALERT
        recompute()
    }

    fun raiseAngry() {
        _alert.value = KokiCharacterState.ANGRY
        recompute()
    }

    fun clearAlert() {
        _alert.value = null
        recompute()
    }

    fun setTransient(state: KokiCharacterState?) {
        _transient.value = state
        recompute()
    }

    fun clearTransient() = setTransient(null)

    private fun recompute() {
        _state.value = _transient.value ?: _alert.value ?: _base.value
    }
}