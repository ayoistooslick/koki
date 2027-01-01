package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.character.KokiCharacterState
import com.koki.character.KokiStateController
import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.STATUS_DISMISSED
import com.koki.data.local.Task
import com.koki.domain.KokiStatePolicy
import org.junit.Test

class KokiStatePolicyTest {
    private val now = 1_700_000_000_000L

    private fun task(id: Long, dueOffsetMs: Long, status: String = "PENDING") =
        Task(id = id, title = "Task $id", dueAt = now + dueOffsetMs, status = status)

    @Test
    fun emptyListIsHappyWithoutAlert() {
        val derived = KokiStatePolicy.derive(emptyList(), now)
        assertThat(derived.base).isEqualTo(KokiCharacterState.HAPPY)
        assertThat(derived.alert).isNull()
    }

    @Test
    fun farFutureTaskIsIdle() {
        val derived = KokiStatePolicy.derive(listOf(task(1, 3 * 24 * 60 * 60 * 1000L)), now)
        assertThat(derived.base).isEqualTo(KokiCharacterState.IDLE)
        assertThat(derived.alert).isNull()
    }

    @Test
    fun taskApproachingWithinDayMakesKokiCurious() {
        val derived = KokiStatePolicy.derive(listOf(task(1, 6 * 60 * 60 * 1000L)), now)
        assertThat(derived.base).isEqualTo(KokiCharacterState.CURIOUS)
        assertThat(derived.alert).isNull()
    }

    @Test
    fun taskDueSoonRaisesAlertWhileBaseStaysCurious() {
        val derived = KokiStatePolicy.derive(listOf(task(1, 10 * 60 * 1000L)), now)
        assertThat(derived.base).isEqualTo(KokiCharacterState.CURIOUS)
        assertThat(derived.alert).isEqualTo(KokiCharacterState.ALERT)
    }

    @Test
    fun overdueTaskMakesKokiAngry() {
        val derived = KokiStatePolicy.derive(listOf(task(1, -5 * 60 * 1000L)), now)
        assertThat(derived.alert).isEqualTo(KokiCharacterState.ANGRY)
    }

    @Test
    fun completedAndDismissedTasksAreIgnored() {
        val tasks = listOf(
            task(1, -60_000L, status = STATUS_COMPLETED),
            task(2, -120_000L, status = STATUS_DISMISSED)
        )
        val derived = KokiStatePolicy.derive(tasks, now)
        assertThat(derived.base).isEqualTo(KokiCharacterState.HAPPY)
        assertThat(derived.alert).isNull()
    }

    @Test
    fun overdueBeatsUpcomingTask() {
        val tasks = listOf(task(1, 3 * 60 * 60 * 1000L), task(2, -60_000L))
        val derived = KokiStatePolicy.derive(tasks, now)
        assertThat(derived.alert).isEqualTo(KokiCharacterState.ANGRY)
    }

    @Test
    fun sharedControllerReflectsAngryAndClearsWhenTaskCompleted() {
        val controller = KokiStateController()
        val overdue = listOf(task(1, -60_000L))
        val derived = KokiStatePolicy.derive(overdue, now)
        controller.setBase(derived.base)
        controller.setAlert(derived.alert)
        assertThat(controller.state.value).isEqualTo(KokiCharacterState.ANGRY)

        val afterComplete = KokiStatePolicy.derive(listOf(task(1, -60_000L, status = STATUS_COMPLETED)), now)
        controller.setBase(afterComplete.base)
        controller.setAlert(afterComplete.alert)
        assertThat(controller.state.value).isEqualTo(KokiCharacterState.HAPPY)
    }

    @Test
    fun transientInteractionWinsAndRestoresAngryState() {
        val controller = KokiStateController()
        controller.setBase(KokiCharacterState.CURIOUS)
        controller.setAlert(KokiCharacterState.ANGRY)
        controller.setTransient(KokiCharacterState.COMPLETED)
        assertThat(controller.state.value).isEqualTo(KokiCharacterState.COMPLETED)
        controller.clearTransient()
        assertThat(controller.state.value).isEqualTo(KokiCharacterState.ANGRY)
    }
}
