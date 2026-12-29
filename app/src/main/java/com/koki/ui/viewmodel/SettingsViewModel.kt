package com.koki.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koki.data.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(private val s: SettingsRepository) : ViewModel() {
    val floatingEnabled = s.floatingEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val gamingMode = s.gamingMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val quietEnabled = s.quietHoursEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val haptic = s.haptic.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val animIntensity = s.animationIntensity.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 100)

    fun setFloating(v: Boolean) = viewModelScope.launch { s.setBool("floating_enabled", v) }
    fun setGaming(v: Boolean) = viewModelScope.launch { s.setBool("gaming_mode", v) }
    fun setQuiet(v: Boolean) = viewModelScope.launch { s.setBool("quiet_hours_enabled", v) }
    fun setHaptic(v: Boolean) = viewModelScope.launch { s.setBool("haptic", v) }
    fun setAnim(v: Int) = viewModelScope.launch { s.setInt("animation_intensity", v) }
}
