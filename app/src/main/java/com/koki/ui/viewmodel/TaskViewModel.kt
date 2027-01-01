package com.koki.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.Task
import com.koki.character.KokiCharacterState
import com.koki.character.KokiStateController
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.domain.KokiStateCoordinator
import com.koki.domain.TaskActionCoordinator
import com.koki.service.CompanionController
import com.koki.util.PermissionRepository
import com.koki.util.TimeFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repo: TaskRepository,
    private val coordinator: TaskActionCoordinator,
    private val settings: SettingsRepository,
    private val permissions: PermissionRepository,
    private val companion: CompanionController,
    private val character: KokiStateController,
    private val stateCoordinator: KokiStateCoordinator
) : ViewModel() {

    val characterState = character.state

    val tasks = repo.observeActive().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val history = repo.observeHistory().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val animationIntensity = settings.animationIntensity.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 100)
    val haptic = settings.haptic.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val floatingEnabled = settings.floatingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val gamingMode = settings.gamingMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val permissionStatus = permissions.status
    val companionRunning = companion.running

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    fun complete(task: Task) = viewModelScope.launch {
        val recurring = task.recurrence != RECURRENCE_NONE
        if (coordinator.complete(task.id)) {
            stateCoordinator.pulse(KokiCharacterState.COMPLETED, 1600L)
            _messages.tryEmit(if (recurring) "Done. The next one is scheduled." else "Done. Nice work.")
        } else {
            _messages.tryEmit("That task is already finished.")
        }
    }

    fun snooze(task: Task, minutes: Int) = viewModelScope.launch {
        val target = System.currentTimeMillis() + minutes * 60_000L
        if (coordinator.snooze(task.id, minutes)) {
            stateCoordinator.pulse(KokiCharacterState.HAPPY, 1000L)
            _messages.tryEmit("Snoozed until ${TimeFormat.time(target)}.")
        } else {
            _messages.tryEmit("That task can no longer be snoozed.")
        }
    }

    fun dismiss(task: Task) = viewModelScope.launch {
        if (coordinator.dismiss(task.id)) {
            _messages.tryEmit(if (task.recurrence != RECURRENCE_NONE) "Skipped to the next occurrence." else "Reminder dismissed.")
        } else {
            _messages.tryEmit("That task is already finished.")
        }
    }

    fun delete(task: Task) = viewModelScope.launch {
        coordinator.delete(task.id)
        _messages.tryEmit("Task deleted.")
    }

    fun setFloating(enabled: Boolean) = viewModelScope.launch {
        settings.setFloatingEnabled(enabled)
        companion.sync()
        _messages.tryEmit(if (enabled) "Companion is on." else "Companion is off.")
    }

    fun refresh() {
        permissions.refresh()
        companion.sync()
        stateCoordinator.refresh()
    }

    fun notify(message: String) {
        _messages.tryEmit(message)
    }

    fun interact() {
        stateCoordinator.pulse(KokiCharacterState.CURIOUS, 1200L)
    }

    fun setCharacterBase(state: KokiCharacterState) = character.setBase(state)
}
