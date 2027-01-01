package com.koki.di

import com.koki.backup.BackupManager
import com.koki.character.KokiStateController
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.domain.KokiStateCoordinator
import com.koki.domain.TaskActionCoordinator
import com.koki.service.CompanionController
import com.koki.service.CompanionSignals
import com.koki.service.ReminderNotifier
import com.koki.service.ReminderScheduler
import com.koki.util.PermissionRepository
import com.koki.widget.WidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Access to app singletons from broadcast receivers, workers, tiles and widgets. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReceiverEntryPoint {
    fun taskRepository(): TaskRepository
    fun settings(): SettingsRepository
    fun scheduler(): ReminderScheduler
    fun notifier(): ReminderNotifier
    fun coordinator(): TaskActionCoordinator
    fun widgetUpdater(): WidgetUpdater
    fun companionController(): CompanionController
    fun companionSignals(): CompanionSignals
    fun permissionRepository(): PermissionRepository
    fun backupManager(): BackupManager
    fun kokiStateCoordinator(): KokiStateCoordinator
    fun kokiStateController(): KokiStateController
}
