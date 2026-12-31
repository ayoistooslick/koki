package com.koki.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.domain.TaskActionCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskEditorViewModel @Inject constructor(
    private val repo: TaskRepository,
    private val coordinator: TaskActionCoordinator,
    settings: SettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val taskId: Long = savedStateHandle.get<Long>("taskId") ?: -1L
    val sharedText: String = savedStateHandle.get<String>("shared")?.let { runCatching { android.net.Uri.decode(it) }.getOrDefault(it) } ?: ""

    private val _task = MutableStateFlow<Task?>(null)
    val task = _task.asStateFlow()

    private val _loaded = MutableStateFlow(taskId <= 0)
    val loaded = _loaded.asStateFlow()

    val defaultSnooze = settings.defaultSnooze
        .stateIn(viewModelScope, SharingStarted.Eagerly, 10)

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved = _saved.asSharedFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        if (taskId > 0) {
            viewModelScope.launch {
                _task.value = repo.get(taskId)
                _loaded.value = true
                if (_task.value == null) _messages.tryEmit("That task no longer exists.")
            }
        }
    }

    fun save(task: Task) = viewModelScope.launch {
        if (task.title.isBlank()) {
            _messages.tryEmit("Add a title first.")
            return@launch
        }
        val success = if (task.id == 0L) {
            coordinator.addTask(task)
            true
        } else {
            coordinator.updateTask(task)
        }
        if (success) _saved.tryEmit(Unit) else _messages.tryEmit("Koki could not save this task.")
    }

    fun delete(task: Task) = viewModelScope.launch {
        coordinator.delete(task.id)
        _saved.tryEmit(Unit)
    }

    fun notify(message: String) = _messages.tryEmit(message)
}
