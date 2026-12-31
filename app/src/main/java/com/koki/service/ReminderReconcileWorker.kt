package com.koki.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.koki.di.ReceiverEntryPoint
import dagger.hilt.android.EntryPointAccessors

/**
 * Low-frequency safety net (every 12 hours). Rebuilds alarm plans in case an
 * alarm was lost (for example after a force stop) and refreshes the widget.
 * No network, no wake-ups beyond two runs per day.
 */
class ReminderReconcileWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val ep = EntryPointAccessors.fromApplication(applicationContext, ReceiverEntryPoint::class.java)
            ep.scheduler().rescheduleAll()
            ep.widgetUpdater().update()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_NAME = "koki-reminder-reconcile"
    }
}
