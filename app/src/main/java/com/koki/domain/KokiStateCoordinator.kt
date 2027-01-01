package com.koki.domain

import com.koki.character.KokiCharacterState
import com.koki.character.KokiStateController
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single owner that keeps [KokiStateController] in step with the real task
 * list. Both the in-app character and the floating companion read the same
 * controller, so they can never disagree about whether a task is due.
 */
@Singleton
class KokiStateCoordinator @Inject constructor(
    private val repo: TaskRepository,
    private val controller: KokiStateController
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false
    private var ticker: Job? = null
    private var pulseJob: Job? = null

    @Volatile
    private var latestTasks: List<Task> = emptyList()

    fun start() {
        if (started) return
        started = true
        scope.launch {
            repo.observeActive().collectLatest { tasks ->
                latestTasks = tasks
                apply(tasks, System.currentTimeMillis())
            }
        }
        ticker = scope.launch {
            while (isActive) {
                delay(10_000)
                apply(latestTasks, System.currentTimeMillis())
            }
        }
    }

    /** Re-evaluates immediately; used after imports and in tests. */
    fun refresh(tasks: List<Task> = latestTasks, now: Long = System.currentTimeMillis()) {
        latestTasks = tasks
        apply(tasks, now)
    }

    private fun apply(tasks: List<Task>, now: Long) {
        val derived = KokiStatePolicy.derive(tasks, now)
        controller.setBase(derived.base)
        controller.setAlert(derived.alert)
    }

    /** Short lived interaction reactions layered over the derived state. */
    fun pulse(state: KokiCharacterState, durationMs: Long = 1400L) {
        pulseJob?.cancel()
        controller.setTransient(state)
        pulseJob = scope.launch {
            delay(durationMs)
            if (controller.transient.value == state) controller.clearTransient()
        }
    }

    fun setDragging(dragging: Boolean) {
        if (dragging) {
            pulseJob?.cancel()
            controller.setTransient(KokiCharacterState.DRAGGING)
        } else if (controller.transient.value == KokiCharacterState.DRAGGING) {
            controller.clearTransient()
        }
    }

    fun stop() {
        ticker?.cancel()
        pulseJob?.cancel()
    }
}
