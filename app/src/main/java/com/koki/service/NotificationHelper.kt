package com.koki.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.koki.MainActivity
import com.koki.R
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.domain.QuietHours
import com.koki.domain.QuietWindow
import com.koki.util.PermissionChecker
import com.koki.util.TimeFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settings: SettingsRepository
) : ReminderNotifier {
    private val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val compat = NotificationManagerCompat.from(ctx)

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alert = NotificationChannel(CHANNEL_ALERT, "Koki reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Task reminders with sound and vibration"
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            val silent = NotificationChannel(CHANNEL_SILENT, "Koki reminders (silent)", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Task reminders without sound or vibration"
                setSound(null, null)
                enableVibration(false)
            }
            val companion = NotificationChannel(CHANNEL_COMPANION, "Koki companion", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while the floating companion is on screen"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannels(listOf(alert, silent, companion))
        }
    }

    private suspend fun channelId(): String {
        val snap = settings.snapshot()
        return if (snap.reminderSound) CHANNEL_ALERT else CHANNEL_SILENT
    }

    override suspend fun postReminder(task: Task, slot: Int, totalSlots: Int, gaming: Boolean): Boolean {
        val snap = settings.snapshot()
        if (QuietHours.isQuiet(System.currentTimeMillis(), QuietWindow(snap.quietHoursEnabled, snap.quietStart, snap.quietEnd))) {
            return false
        }
        if (!PermissionChecker.notificationsGranted(ctx)) return false

        val now = System.currentTimeMillis()
        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_TASK
            putExtra(MainActivity.EXTRA_TASK_ID, task.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            ctx, notificationId(task.id), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = when {
            gaming -> "Gaming alert ${(slot + 1).coerceAtMost(totalSlots.coerceAtLeast(1))} of ${totalSlots.coerceAtLeast(1)} · due ${TimeFormat.time(task.dueAt)}"
            now >= task.dueAt -> "Due now · ${TimeFormat.time(task.dueAt)}"
            else -> "Due ${TimeFormat.relative(task.dueAt, now)} · ${TimeFormat.time(task.dueAt)}"
        }

        val builder = NotificationCompat.Builder(ctx, channelId())
            .setSmallIcon(R.drawable.ic_stat_koki)
            .setColor(Color.parseColor("#B8F36B"))
            .setContentTitle(task.title)
            .setContentText(body)
            .setSubText(task.category)
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(now)
            .setShowWhen(true)
            .setGroup(GROUP_REMINDERS)
            .addAction(0, "Done", actionIntent(task.id, ReminderReceiver.ACTION_COMPLETE, 1, null))
            .addAction(0, "Snooze ${TimeFormat.duration(task.snoozeMinutes)}", actionIntent(task.id, ReminderReceiver.ACTION_SNOOZE, 2, task.snoozeMinutes))
            .addAction(0, "Dismiss", actionIntent(task.id, ReminderReceiver.ACTION_DISMISS, 3, null))

        if (task.notes.isNotBlank()) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText("${task.notes}\n\n$body"))
        }

        val notification = builder.build()
        try {
            compat.notify(notificationId(task.id), notification)
        } catch (_: SecurityException) {
            return false
        }
        return true
    }

    private fun actionIntent(taskId: Long, action: String, offset: Int, snoozeMinutes: Int?): PendingIntent {
        val intent = Intent(ctx, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
            if (snoozeMinutes != null) putExtra(ReminderReceiver.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        return PendingIntent.getBroadcast(
            ctx,
            "${action}:$taskId:$offset".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    override fun cancelForTask(taskId: Long) {
        compat.cancel(notificationId(taskId))
    }

    override fun cancelAll() {
        compat.cancelAll()
    }

    /**
     * Low-importance ongoing notification required while the overlay service is
     * active. It has a Hide action and opens the app on tap.
     */
    fun buildCompanionNotification(): Notification {
        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            ctx, 9001, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hideIntent = Intent(ctx, FloatingCompanionService::class.java).apply {
            action = FloatingCompanionService.ACTION_HIDE
        }
        val hidePi = PendingIntent.getService(
            ctx, 9002, hideIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(ctx, CHANNEL_COMPANION)
            .setSmallIcon(R.drawable.ic_stat_koki)
            .setColor(Color.parseColor("#B8F36B"))
            .setContentTitle("Koki is with you")
            .setContentText("Tap the companion for your task panel.")
            .setContentIntent(openPi)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Hide", hidePi)
            .build()
    }

    companion object {
        const val CHANNEL_ALERT = "koki_reminders"
        const val CHANNEL_SILENT = "koki_reminders_silent"
        const val CHANNEL_COMPANION = "koki_companion"
        const val GROUP_REMINDERS = "koki_tasks"
        const val COMPANION_NOTIFICATION_ID = 9000

        /** One stable notification id per task prevents stacked duplicate reminders. */
        fun notificationId(taskId: Long): Int = (taskId xor (taskId ushr 32)).toInt()
    }
}
