package com.koki.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.backup.BackupManager
import com.koki.data.prefs.SettingsRepository
import com.koki.service.CompanionController
import com.koki.service.ReminderScheduler
import com.koki.util.PermissionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val permissions: PermissionRepository,
    private val backup: BackupManager,
    private val companion: CompanionController
) : ViewModel() {

    val floatingEnabled = settings.floatingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val gamingMode = settings.gamingMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val autoGameDetect = settings.autoGameDetect.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val quietEnabled = settings.quietHoursEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val quietStart = settings.quietStart.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 22 * 60)
    val quietEnd = settings.quietEnd.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 7 * 60)
    val haptic = settings.haptic.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val animIntensity = settings.animationIntensity.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 100)
    val defaultSnooze = settings.defaultSnooze.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 10)
    val reminderSound = settings.reminderSound.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val companionBellEnabled = settings.companionBellEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val companionBellVolume = settings.companionBellVolume.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 70)
    val companionBellPolicy = settings.companionBellPolicy.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "once")
    val companionAnchor = settings.companionAnchor.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "right")
    val companionSize = settings.companionSize.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "standard")
    val companionTuckAtEdge = settings.companionTuckAtEdge.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val permissionStatus = permissions.status
    val companionRunning = companion.running

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    fun setFloating(value: Boolean) = viewModelScope.launch {
        settings.setFloatingEnabled(value)
        companion.sync()
    }

    fun setGaming(value: Boolean) = viewModelScope.launch {
        settings.setGamingMode(value)
        scheduler.rescheduleAll()
        companion.sync()
        _messages.tryEmit(
            if (value) "Gaming mode on. Reminders use the 5-step alert sequence."
            else "Gaming mode off. Normal reminders resumed."
        )
    }

    fun setAutoGameDetect(value: Boolean) = viewModelScope.launch {
        settings.setAutoGameDetect(value)
        companion.sync()
    }

    fun setQuietEnabled(value: Boolean) = viewModelScope.launch {
        settings.setQuietHoursEnabled(value)
        scheduler.rescheduleAll()
    }

    fun setQuietStart(minuteOfDay: Int) = viewModelScope.launch {
        settings.setQuietStart(minuteOfDay)
        scheduler.rescheduleAll()
    }

    fun setQuietEnd(minuteOfDay: Int) = viewModelScope.launch {
        settings.setQuietEnd(minuteOfDay)
        scheduler.rescheduleAll()
    }

    fun setHaptic(value: Boolean) = viewModelScope.launch { settings.setHaptic(value) }

    fun setAnimIntensity(value: Int) = viewModelScope.launch { settings.setAnimationIntensity(value) }

    fun setDefaultSnooze(minutes: Int) = viewModelScope.launch { settings.setDefaultSnooze(minutes) }

    fun setReminderSound(value: Boolean) = viewModelScope.launch { settings.setReminderSound(value) }
    fun setCompanionBellEnabled(value: Boolean) = viewModelScope.launch { settings.setCompanionBellEnabled(value) }
    fun setCompanionBellVolume(value: Int) = viewModelScope.launch { settings.setCompanionBellVolume(value) }
    fun setCompanionBellPolicy(value: String) = viewModelScope.launch { settings.setCompanionBellPolicy(value) }

    fun setCompanionAnchor(anchor: String) = viewModelScope.launch {
        val fraction = when (anchor) {
            "top" -> 0.82f
            "left" -> 0.30f
            else -> 0.24f
        }
        settings.setCompanionAnchor(anchor, fraction)
        companion.sync()
    }

    fun setCompanionSize(size: String) = viewModelScope.launch {
        settings.setCompanionSize(size)
    }

    fun setCompanionTuckAtEdge(value: Boolean) = viewModelScope.launch {
        settings.setCompanionTuckAtEdge(value)
    }

    fun resetCompanionPosition() = viewModelScope.launch {
        settings.resetCompanionPosition()
        companion.sync()
        _messages.tryEmit("Companion position reset to the upper-right edge.")
    }

    fun refresh() {
        permissions.refresh()
        companion.sync()
    }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        try {
            val count = backup.exportTo(uri)
            _messages.tryEmit("Backup saved with $count tasks.")
        } catch (e: Exception) {
            _messages.tryEmit(e.message ?: "Koki could not export the backup.")
        }
    }

    fun restoreBackup(uri: Uri, replace: Boolean) = viewModelScope.launch {
        try {
            val count = backup.restoreFrom(uri, replace)
            _messages.tryEmit("Restored $count tasks. Reminders rescheduled.")
        } catch (e: Exception) {
            _messages.tryEmit(e.message ?: "Koki could not restore that backup.")
        }
    }
}
