package com.koki.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface CompanionEvent {
    data class Due(val taskId: Long, val title: String, val urgent: Boolean) : CompanionEvent
    data class Cleared(val taskId: Long) : CompanionEvent
}

/** In-process event bridge from reminders and task actions to the overlay service. */
@Singleton
class CompanionSignals @Inject constructor() {
    private val _events = MutableSharedFlow<CompanionEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    fun due(taskId: Long, title: String, urgent: Boolean) {
        _events.tryEmit(CompanionEvent.Due(taskId, title, urgent))
    }

    fun cleared(taskId: Long) {
        _events.tryEmit(CompanionEvent.Cleared(taskId))
    }
}
