package com.koki.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settings: SettingsRepository
) {
    private val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(task: Task) {
        cancel(task.id)
        if (task.status != "PENDING") return
        val now = System.currentTimeMillis()
        val gaming = runBlockingGet { settings.gamingMode.first() }
        val quiet = isQuietNow(settings)
        if (gaming) {
            val times = listOf(0L, 2, 5, 10, 20).map { task.dueAt + it * 60_000L }
            times.forEachIndexed { idx, t ->
                if (t > now) scheduleAlarm(task.id, t, "gaming", idx)
            }
        } else {
            val mins = task.reminderMinutes.split(",").mapNotNull { it.trim().toIntOrNull() }
            val times = mutableListOf(task.dueAt)
            mins.forEach { m -> times.add(task.dueAt - m * 60_000L) }
            times.distinct().forEach { t ->
                if (t > now) scheduleAlarm(task.id, t, "normal", 0)
            }
        }
    }

    fun cancel(taskId: Long) {
        for (i in 0..4) {
            val pi = pendingIntent(taskId, i)
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun scheduleAlarm(taskId: Long, triggerAt: Long, mode: String, index: Int) {
        val pi = pendingIntent(taskId, index)
        val info = AlarmManager.AlarmClockInfo(triggerAt, null)
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun pendingIntent(taskId: Long, index: Int): PendingIntent {
        val intent = Intent(ctx, ReminderReceiver::class.java).apply {
            action = "com.koki.REMINDER"
            putExtra("taskId", taskId)
            putExtra("index", index)
        }
        return PendingIntent.getBroadcast(
            ctx, (taskId * 10 + index).toInt(),
            intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun isQuietNow(settings: SettingsRepository): Boolean = false

    private fun <T> runBlockingGet(block: suspend () -> T): T {
        return kotlinx.coroutines.runBlocking { block() }
    }
}
