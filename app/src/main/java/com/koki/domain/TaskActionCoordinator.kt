package com.koki.domain

import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.service.CompanionSignals
import com.koki.service.ReminderNotifier
import com.koki.service.ReminderScheduler
import com.koki.widget.WidgetUpdater
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for changing task state. Every caller (app UI,
 * notification actions, floating panel, widget, share capture) goes through
 * this class so database state, alarms, notifications, widget and companion
 * always stay in step.
 */
@Singleton
class TaskActionCoordinator @Inject constructor(
    private val repo: TaskRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val widget: WidgetUpdater,
    private val signals: CompanionSignals,
    private val settings: SettingsRepository
) {
    suspend fun addTask(task: Task, now: Long = System.currentTimeMillis()): Long {
        val id = repo.add(
            task.copy(
                id = 0,
                title = task.title.trim(),
                notes = task.notes.trim(),
                status = STATUS_PENDING,
                snoozedUntil = 0,
                completedAt = 0,
                createdAt = now,
                updatedAt = now
            )
        )
        repo.get(id)?.let { scheduler.schedule(it) }
        afterChange()
        return id
    }

    /** Saves edits. Cancels old alarms/notifications and schedules the new plan. */
    suspend fun updateTask(task: Task, now: Long = System.currentTimeMillis()): Boolean {
        val existing = repo.get(task.id) ?: return false
        scheduler.cancel(existing.id)
        notifier.cancelForTask(existing.id)
        val updated = task.copy(
            title = task.title.trim(),
            notes = task.notes.trim(),
            recurrenceInterval = task.recurrenceInterval.coerceAtLeast(1),
            snoozeMinutes = task.snoozeMinutes.coerceAtLeast(1),
            updatedAt = now
        )
        repo.update(updated)
        repo.get(updated.id)?.let { saved ->
            if (saved.status == STATUS_PENDING) scheduler.schedule(saved)
        }
        afterChange()
        return true
    }

    suspend fun complete(taskId: Long, now: Long = System.currentTimeMillis()): Boolean {
        val task = repo.get(taskId) ?: return false
        if (task.status != STATUS_PENDING) return false

        // Cancel timers and notifications before changing state so a late alarm
        // cannot fire for a task that was just completed.
        scheduler.cancel(taskId)
        notifier.cancelForTask(taskId)

        if (!repo.completeAtomic(taskId, now)) return false

        // A recurring task keeps living: history holds the completed occurrence,
        // a new pending occurrence is created for the next due time.
        val nextDue = RecurrenceCalculator.nextDue(task, now)
        if (nextDue != null) {
            val nextId = repo.add(
                task.copy(
                    id = 0,
                    dueAt = nextDue,
                    status = STATUS_PENDING,
                    snoozedUntil = 0,
                    completedAt = 0,
                    createdAt = now,
                    updatedAt = now
                )
            )
            repo.get(nextId)?.let { scheduler.schedule(it) }
        }

        signals.cleared(taskId)
        afterChange()
        return true
    }

    suspend fun snooze(taskId: Long, minutes: Int, now: Long = System.currentTimeMillis()): Boolean {
        val task = repo.get(taskId) ?: return false
        if (task.status != STATUS_PENDING) return false
        val mins = minutes.coerceIn(1, 60 * 24 * 7)
        val newDue = now + mins * 60_000L

        // Remove the old plan first, then put the single replacement in place.
        scheduler.cancel(taskId)
        notifier.cancelForTask(taskId)
        if (!repo.snoozeAtomic(taskId, newDue, now)) return false

        // The snooze wake time is the one replacement reminder (in gaming mode the
        // planner still expands it into the configured gaming sequence).
        repo.get(taskId)?.let { scheduler.schedule(it.copy(reminderMinutes = "0")) }
        signals.cleared(taskId)
        afterChange()
        return true
    }

    /**
     * Stops reminding without completing the task. One-off tasks move to history
     * as DISMISSED. Recurring tasks skip to their next occurrence.
     */
    suspend fun dismiss(taskId: Long, now: Long = System.currentTimeMillis()): Boolean {
        val task = repo.get(taskId) ?: return false
        if (task.status != STATUS_PENDING) return false

        scheduler.cancel(taskId)
        notifier.cancelForTask(taskId)

        val nextDue = RecurrenceCalculator.nextDue(task, now)
        if (nextDue != null) {
            repo.update(task.copy(dueAt = nextDue, snoozedUntil = 0, updatedAt = now))
            repo.get(taskId)?.let { scheduler.schedule(it) }
        } else {
            if (!repo.dismissAtomic(taskId, now)) return false
        }

        signals.cleared(taskId)
        afterChange()
        return true
    }

    suspend fun delete(taskId: Long) {
        scheduler.cancel(taskId)
        notifier.cancelForTask(taskId)
        repo.deleteById(taskId)
        signals.cleared(taskId)
        afterChange()
    }

    suspend fun complete(task: Task, now: Long = System.currentTimeMillis()): Boolean = complete(task.id, now)
    suspend fun snooze(task: Task, minutes: Int, now: Long = System.currentTimeMillis()): Boolean = snooze(task.id, minutes, now)
    suspend fun dismiss(task: Task, now: Long = System.currentTimeMillis()): Boolean = dismiss(task.id, now)

    /** Default snooze length stored in settings, used for new tasks. */
    suspend fun defaultSnoozeMinutes(): Int = settings.snapshot().defaultSnooze

    private suspend fun afterChange() {
        try {
            widget.update()
        } catch (_: Exception) {
            // Widget host may be unavailable; task state is already saved.
        }
    }
}
