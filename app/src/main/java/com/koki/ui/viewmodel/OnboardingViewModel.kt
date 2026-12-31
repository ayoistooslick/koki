package com.koki.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.data.prefs.SettingsRepository
import com.koki.service.CompanionController
import com.koki.util.PermissionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val permissions: PermissionRepository,
    private val companion: CompanionController
) : ViewModel() {

    val permissionStatus = permissions.status

    fun refreshPermissions() {
        permissions.refresh()
    }

    fun finish(onDone: () -> Unit) = viewModelScope.launch {
        settings.setOnboardingCompleted(true)
        permissions.refresh()
        companion.sync()
        onDone()
    }
}
