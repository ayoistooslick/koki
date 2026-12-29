package com.koki.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.di.ReceiverEntryPoint
import com.koki.util.QuietHours
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, ReceiverEntryPoint::class.java)
        val repo = ep.taskRepository()
        val settings = ep.settings()
        val scheduler = ep.scheduler()
        val notif = ep.notifications()
        val taskId = intent.getLongExtra("taskId", -1L)
        if (taskId < 0) return

        when (intent.action) {
            "com.koki.REMINDER" -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val task = repo.get(taskId)
                        if (task != null && task.status == "PENDING") {
                            val index = intent.getIntExtra("index", 0)
                            if (!QuietHours.isActive(settings)) {
                                notif.postReminder(task, index)
                            }
                            // floating alert handled by companion service if running
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            "com.koki.COMPLETE" -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val task = repo.get(taskId)
                        if (task != null) {
                            repo.update(task.copy(status = "COMPLETED", completedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
                            scheduler.cancel(taskId)
                            notif.cancelForTask(taskId)
                        }
                    } finally { pending.finish() }
                }
            }
            "com.koki.SNOOZE" -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val task = repo.get(taskId)
                        if (task != null) {
                            val snoozeMins = settings.defaultSnooze.first()
                            val newDue = System.currentTimeMillis() + snoozeMins * 60_000L
                            repo.update(task.copy(dueAt = newDue, snoozedUntil = newDue, updatedAt = System.currentTimeMillis()))
                            scheduler.cancel(taskId)
                            notif.cancelForTask(taskId)
                            scheduler.schedule(repo.get(taskId)!!)
                        }
                    } finally { pending.finish() }
                }
            }
        }
    }
}
