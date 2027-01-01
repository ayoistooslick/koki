package com.koki

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.koki.domain.KokiStateCoordinator
import com.koki.service.CompanionController
import com.koki.service.NotificationHelper
import com.koki.service.ReminderReconcileWorker
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class KokiApp : Application() {
    @Inject lateinit var companion: CompanionController
    @Inject lateinit var notifications: NotificationHelper
    @Inject lateinit var stateCoordinator: KokiStateCoordinator

    override fun onCreate() {
        super.onCreate()
        // Create notification channels early so preferences and Android settings match.
        notifications.hashCode()
        // Shared character state follows the real task list for app and overlay.
        stateCoordinator.start()
        companion.init()

        // Low-frequency safety net: rebuilds alarms every 12 hours.
        val request = PeriodicWorkRequestBuilder<ReminderReconcileWorker>(12, TimeUnit.HOURS).build()
        try {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                ReminderReconcileWorker.UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (_: Exception) {
        }
    }
}
