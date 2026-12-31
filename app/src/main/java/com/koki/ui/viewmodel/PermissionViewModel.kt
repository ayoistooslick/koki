package com.koki.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.data.prefs.SettingsRepository
import com.koki.service.CompanionController
import com.koki.util.PermissionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PermissionViewModel @Inject constructor(
    private val permissions: PermissionRepository,
    private val companion: CompanionController,
    private val settings: SettingsRepository
) : ViewModel() {

    val status = permissions.status
    val companionRunning = companion.running
    val floatingEnabled = settings.floatingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun refresh() {
        permissions.refresh()
        companion.sync()
    }

    fun setFloating(value: Boolean) = viewModelScope.launch {
        settings.setFloatingEnabled(value)
        companion.sync()
    }
}
