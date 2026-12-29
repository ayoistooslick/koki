package com.koki.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import com.koki.service.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repo: TaskRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {
    val tasks = repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(task: Task) {
        viewModelScope.launch {
            val id = repo.add(task)
            scheduler.schedule(repo.get(id)!!)
        }
    }
    fun complete(task: Task) {
        viewModelScope.launch {
            repo.update(task.copy(status = "COMPLETED", completedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
            scheduler.cancel(task.id)
        }
    }
    fun snooze(task: Task, minutes: Int) {
        viewModelScope.launch {
            val newDue = System.currentTimeMillis() + minutes * 60_000L
            repo.update(task.copy(dueAt = newDue, snoozedUntil = newDue, updatedAt = System.currentTimeMillis()))
            scheduler.cancel(task.id)
            scheduler.schedule(repo.get(task.id)!!)
        }
    }
    fun delete(task: Task) {
        viewModelScope.launch {
            repo.delete(task)
            scheduler.cancel(task.id)
        }
    }
}
