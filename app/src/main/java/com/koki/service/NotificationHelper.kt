package com.koki.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.koki.MainActivity
import com.koki.R
import com.koki.data.local.Task
import com.koki.util.QuietHours
import com.koki.data.prefs.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settings: SettingsRepository
) {
    private val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("koki_reminders", "Koki reminders", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "Task reminders from Koki"
            nm.createNotificationChannel(channel)
            val quiet = NotificationChannel("koki_quiet", "Koki quiet", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(quiet)
        }
    }

    fun postReminder(task: Task, index: Int) {
        if (QuietHours.isActive(settings)) return
        val intent = Intent(ctx, MainActivity::class.java).apply {
            putExtra("taskId", task.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(ctx, task.id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val completeIntent = Intent(ctx, ReminderReceiver::class.java).apply {
            action = "com.koki.COMPLETE"; putExtra("taskId", task.id)
        }
        val completePi = PendingIntent.getBroadcast(ctx, (task.id * 100 + index).toInt(), completeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val snoozeIntent = Intent(ctx, ReminderReceiver::class.java).apply {
            action = "com.koki.SNOOZE"; putExtra("taskId", task.id)
        }
        val snoozePi = PendingIntent.getBroadcast(ctx, (task.id * 100 + index + 1).toInt(), snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notif = NotificationCompat.Builder(ctx, "koki_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(task.title)
            .setContentText(if (index == 0) "Due now" else "Still waiting on this")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .addAction(0, "Done", completePi)
            .addAction(0, "Snooze", snoozePi)
            .setGroup("koki_tasks")
            .build()
        nm.notify(task.id.toInt() + index * 1000, notif)
    }

    fun cancelForTask(taskId: Long) {
        for (i in 0..4) nm.cancel(taskId.toInt() + i * 1000)
    }
}
