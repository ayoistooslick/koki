package com.koki.di

import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.service.NotificationHelper
import com.koki.service.ReminderScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReceiverEntryPoint {
    fun taskRepository(): TaskRepository
    fun settings(): SettingsRepository
    fun scheduler(): ReminderScheduler
    fun notifications(): NotificationHelper
}
