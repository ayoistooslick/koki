package com.koki.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.domain.GAMING_SEQUENCE_MINUTES
import com.koki.domain.MAX_REMINDER_SLOTS
import com.koki.domain.QuietWindow
import com.koki.domain.ReminderPlanner
import com.koki.domain.ReminderPolicy
import com.koki.util.GameState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settings: SettingsRepository,
    private val repo: TaskRepository
) {
    private val alarmManager = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    suspend fun policy(): ReminderPolicy {
        val s = settings.snapshot()
        return ReminderPolicy(
            gamingMode = s.gamingMode || GameState.gameForeground,
            quiet = QuietWindow(s.quietHoursEnabled, s.quietStart, s.quietEnd)
        )
    }

    /** Replaces every alarm for [task] with a fresh plan. */
    suspend fun schedule(task: Task) = scheduleWithPolicy(task, policy())

    fun scheduleWithPolicy(task: Task, policy: ReminderPolicy, now: Long = System.currentTimeMillis()) {
        cancel(task.id)
        if (task.status != STATUS_PENDING) return
        val plan = ReminderPlanner.plan(task, now, policy, ZoneId.systemDefault())
        val total = plan.size
        plan.forEach { reminder ->
            val pi = pendingIntent(task.id, reminder.slot, total, reminder.gaming)
            setAlarm(pi, reminder.triggerAt)
        }
    }

    /** Reschedules every pending task. Used after boot, time changes and policy changes. */
    suspend fun rescheduleAll() {
        val p = policy()
        val pending = repo.pending()
        // Cancel every slot of every known task first, then plan each pending task.
        repo.all().forEach { cancel(it.id) }
        pending.forEach { scheduleWithPolicy(it, p) }
    }

    /** Cancels all possible alarm slots for one task. */
    fun cancel(taskId: Long) {
        for (slot in 0 until MAX_REMINDER_SLOTS) {
            val pi = basePendingIntent(taskId, slot)
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun setAlarm(pi: PendingIntent, triggerAt: Long) {
        val now = System.currentTimeMillis()
        if (triggerAt <= now) return
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun pendingIntent(taskId: Long, slot: Int, totalSlots: Int, gaming: Boolean): PendingIntent {
        val intent = baseIntent(taskId, slot).apply {
            putExtra(ReminderReceiver.EXTRA_SLOT, slot)
            putExtra(ReminderReceiver.EXTRA_TOTAL, totalSlots)
            putExtra(ReminderReceiver.EXTRA_GAMING, gaming)
        }
        return PendingIntent.getBroadcast(
            ctx,
            requestCode(taskId, slot),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun basePendingIntent(taskId: Long, slot: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx,
            requestCode(taskId, slot),
            baseIntent(taskId, slot),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun baseIntent(taskId: Long, @Suppress("UNUSED_PARAMETER") slot: Int): Intent =
        Intent(ctx, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMINDER
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
        }

    private fun requestCode(taskId: Long, slot: Int): Int = "$taskId:$slot".hashCode()

    companion object {
        val GAMING_DELAY_MINUTES = GAMING_SEQUENCE_MINUTES
    }
}
