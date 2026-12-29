package com.koki.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.koki.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(nav: NavController, vm: SettingsViewModel = hiltViewModel()) {
    val floating by vm.floatingEnabled.collectAsState()
    val gaming by vm.gamingMode.collectAsState()
    val quiet by vm.quietEnabled.collectAsState()
    val haptic by vm.haptic.collectAsState()
    val anim by vm.animIntensity.collectAsState()
    Column(Modifier.padding(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        SettingSwitch("Floating companion", floating, vm::setFloating)
        SettingSwitch("Gaming notification mode", gaming, vm::setGaming)
        SettingSwitch("Quiet hours", quiet, vm::setQuiet)
        SettingSwitch("Haptic feedback", haptic, vm::setHaptic)
        Spacer(Modifier.height(8.dp))
        Text("Animation intensity: $anim%")
        Slider(value = anim / 100f, onValueChange = { vm.setAnim((it * 100).toInt()) })
        Spacer(Modifier.height(12.dp))
        Text("Quick Settings tile: add Koki from your notification shade to toggle the companion.")
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { nav.popBackStack() }) { Text("Back") }
    }
}

@Composable
fun SettingSwitch(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}
