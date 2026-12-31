package com.koki.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.koki.data.local.STATUS_PENDING
import com.koki.di.ReceiverEntryPoint
import com.koki.domain.QuietHours
import com.koki.domain.QuietWindow
import com.koki.util.GameState
import com.koki.util.PermissionChecker
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Handles reminder alarms and notification / panel actions in one place. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in ALLOWED_ACTIONS) return
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(appCtx, ReceiverEntryPoint::class.java)
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                if (taskId < 0) return@launch
                when (action) {
                    ACTION_REMINDER -> handleReminder(appCtx, intent, taskId, ep)
                    ACTION_COMPLETE -> ep.coordinator().complete(taskId)
                    ACTION_SNOOZE -> {
                        val task = ep.taskRepository().get(taskId)
                        val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, task?.snoozeMinutes ?: 10)
                        ep.coordinator().snooze(taskId, minutes)
                    }
                    ACTION_DISMISS -> ep.coordinator().dismiss(taskId)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handleReminder(
        appCtx: Context,
        intent: Intent,
        taskId: Long,
        ep: ReceiverEntryPoint
    ) {
        val repo = ep.taskRepository()
        val scheduler = ep.scheduler()
        val notifier = ep.notifier()
        val settings = ep.settings()
        val signals = ep.companionSignals()

        val task = repo.get(taskId)
        if (task == null || task.status != STATUS_PENDING) {
            notifier.cancelForTask(taskId)
            return
        }

        val snap = settings.snapshot()
        val now = System.currentTimeMillis()
        val quiet = QuietWindow(snap.quietHoursEnabled, snap.quietStart, snap.quietEnd)
        if (QuietHours.isQuiet(now, quiet)) {
            // Quiet hours were turned on after this alarm was planned. Move it to
            // the end of quiet hours instead of dropping it.
            scheduler.schedule(task)
            return
        }

        val slot = intent.getIntExtra(EXTRA_SLOT, 0)
        val total = intent.getIntExtra(EXTRA_TOTAL, 1)
        val gaming = intent.getBooleanExtra(EXTRA_GAMING, false) || snap.gamingMode || GameState.gameForeground

        // Notification is always attempted (fallback when no overlay). It uses a
        // stable id per task, so repeated slots replace instead of stacking.
        notifier.postReminder(task, slot, total, gaming)

        // When the companion is visible and gaming is not active, Koki also reacts.
        val overlay = PermissionChecker.overlayGranted(appCtx)
        if (snap.floatingEnabled && overlay && !snap.gamingMode && !GameState.gameForeground) {
            signals.due(task.id, task.title, urgent = now >= task.dueAt + 60_000L)
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.koki.action.REMINDER"
        const val ACTION_COMPLETE = "com.koki.action.COMPLETE"
        const val ACTION_SNOOZE = "com.koki.action.SNOOZE"
        const val ACTION_DISMISS = "com.koki.action.DISMISS"

        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_SLOT = "slot"
        const val EXTRA_TOTAL = "total"
        const val EXTRA_GAMING = "gaming"
        const val EXTRA_SNOOZE_MINUTES = "snoozeMinutes"

        val ALLOWED_ACTIONS = setOf(ACTION_REMINDER, ACTION_COMPLETE, ACTION_SNOOZE, ACTION_DISMISS)
    }
}
