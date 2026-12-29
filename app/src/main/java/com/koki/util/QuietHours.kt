package com.koki.util

import com.koki.data.prefs.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

object QuietHours {
    fun isActive(settings: SettingsRepository): Boolean {
        return runBlocking {
            if (!settings.quietHoursEnabled.first()) return@runBlocking false
            val start = settings.quietStart.first()
            val end = settings.quietEnd.first()
            val now = java.util.Calendar.getInstance()
            val mins = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
            if (start < end) mins in start until end
            else mins >= start || mins < end
        }
    }
}
