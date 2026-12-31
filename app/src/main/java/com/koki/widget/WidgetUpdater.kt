package com.koki.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.koki.MainActivity
import com.koki.R
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import com.koki.util.TimeFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface WidgetUpdater {
    suspend fun update()
}

@Singleton
class KokiWidgetUpdater @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: TaskRepository
) : WidgetUpdater {
    override suspend fun update() {
        val tasks = repo.pending()
        WidgetRenderer.updateAll(ctx, tasks)
    }
}

object WidgetRenderer {
    fun updateAll(ctx: Context, pendingTasks: List<Task>) {
        val manager = AppWidgetManager.getInstance(ctx) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(ctx, KokiWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        val next = pendingTasks.minByOrNull { it.dueAt }
        for (id in ids) {
            manager.updateAppWidget(id, buildViews(ctx, next, pendingTasks.size, now))
        }
    }

    fun buildViews(ctx: Context, next: Task?, activeCount: Int, now: Long): RemoteViews {
        val views = RemoteViews(ctx.packageName, R.layout.koki_widget)
        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (next != null) putExtra(MainActivity.EXTRA_TASK_ID, next.id)
        }
        val openPi = PendingIntent.getActivity(
            ctx, 7000, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPi)

        if (next == null) {
            views.setTextViewText(R.id.widget_count, "ALL CLEAR")
            views.setTextViewText(R.id.widget_title, "Nothing due")
            views.setTextViewText(R.id.widget_due, "Tap to plan your day")
            views.setViewVisibility(R.id.widget_done, View.GONE)
        } else {
            views.setTextViewText(
                R.id.widget_count,
                if (activeCount == 1) "1 ACTIVE" else "$activeCount ACTIVE"
            )
            views.setTextViewText(R.id.widget_title, next.title)
            views.setTextViewText(
                R.id.widget_due,
                "${TimeFormat.relative(next.dueAt, now)} · ${TimeFormat.dayLabel(next.dueAt, now)}, ${TimeFormat.time(next.dueAt)}"
            )
            views.setViewVisibility(R.id.widget_done, View.VISIBLE)
            val doneIntent = Intent(ctx, WidgetActionReceiver::class.java).apply {
                action = WidgetActionReceiver.ACTION_DONE
                putExtra(MainActivity.EXTRA_TASK_ID, next.id)
            }
            val donePi = PendingIntent.getBroadcast(
                ctx, 7001, doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_done, donePi)
        }
        return views
    }
}
