package com.koki.domain

import com.koki.character.KokiCharacterState
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task

data class KokiDerivedState(
    val base: KokiCharacterState,
    val alert: KokiCharacterState?
)

/**
 * Derives Koki's expression from the real task state.
 *
 * This is pure so both the app and overlay (through the shared controller)
 * and the unit tests agree on exactly when Koki looks curious, worried (a
 * task due soon), or angry/displeased (an overdue task). No fake timers:
 * completing, dismissing or rescheduling a task changes the task list and the
 * expression updates with it.
 */
object KokiStatePolicy {
    const val DUE_SOON_MS = 10 * 60 * 1000L
    const val APPROACHING_MS = 24 * 60 * 60 * 1000L

    fun derive(tasks: List<Task>, now: Long): KokiDerivedState {
        val pending = tasks.filter { it.status == STATUS_PENDING }
        if (pending.isEmpty()) {
            return KokiDerivedState(base = KokiCharacterState.HAPPY, alert = null)
        }
        val overdue = pending.any { it.dueAt <= now }
        val next = pending.minByOrNull { it.dueAt }
        val untilNext = (next?.dueAt ?: Long.MAX_VALUE) - now

        val alert = when {
            overdue -> KokiCharacterState.ANGRY
            untilNext in 0..DUE_SOON_MS -> KokiCharacterState.ALERT
            else -> null
        }
        val base = when {
            untilNext in 0..APPROACHING_MS -> KokiCharacterState.CURIOUS
            else -> KokiCharacterState.IDLE
        }
        return KokiDerivedState(base = base, alert = alert)
    }
}
