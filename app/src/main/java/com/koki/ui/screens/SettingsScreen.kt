package com.koki.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.koki.BuildConfig
import com.koki.data.local.SNOOZE_OPTIONS
import com.koki.domain.QuietHours
import com.koki.ui.components.GlassButton
import com.koki.ui.components.GlassChip
import com.koki.ui.components.GlassDivider
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.KokiSwitch
import com.koki.ui.components.KokiTopBar
import com.koki.ui.components.LocalHapticEnabled
import com.koki.ui.components.StatusBadge
import com.koki.ui.components.kokiSliderColors
import com.koki.ui.theme.Koki
import com.koki.ui.viewmodel.SettingsViewModel
import com.koki.util.TimeFormat
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(nav: NavController, vm: SettingsViewModel = hiltViewModel()) {
    val p = Koki.palette
    val floating by vm.floatingEnabled.collectAsState()
    val gaming by vm.gamingMode.collectAsState()
    val autoDetect by vm.autoGameDetect.collectAsState()
    val quiet by vm.quietEnabled.collectAsState()
    val quietStart by vm.quietStart.collectAsState()
    val quietEnd by vm.quietEnd.collectAsState()
    val haptic by vm.haptic.collectAsState()
    val anim by vm.animIntensity.collectAsState()
    val defaultSnooze by vm.defaultSnooze.collectAsState()
    val reminderSound by vm.reminderSound.collectAsState()
    val bellEnabled by vm.companionBellEnabled.collectAsState()
    val bellVolume by vm.companionBellVolume.collectAsState()
    val bellPolicy by vm.companionBellPolicy.collectAsState()
    val status by vm.permissionStatus.collectAsState()
    val running by vm.companionRunning.collectAsState()
    val companionAnchor by vm.companionAnchor.collectAsState()
    val companionSize by vm.companionSize.collectAsState()
    val companionTuckAtEdge by vm.companionTuckAtEdge.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var editQuietStart by remember { mutableStateOf(false) }
    var editQuietEnd by remember { mutableStateOf(false) }
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingRestore = uri
    }

    val zone = ZoneId.systemDefault()
    val quietStartMillis = remember(quietStart) {
        LocalDate.now(zone).atStartOfDay(zone).plusMinutes(quietStart.toLong()).toInstant().toEpochMilli()
    }
    val quietEndMillis = remember(quietEnd) {
        LocalDate.now(zone).atStartOfDay(zone).plusMinutes(quietEnd.toLong()).toInstant().toEpochMilli()
    }

    val companionSubtitle = when {
        gaming -> "Paused while Gaming mode is on."
        !status.overlay -> "Needs display-over-other-apps access."
        running -> "Visible on screen. Tap it for the task panel."
        floating -> "On. Starting when a foreground screen is available."
        else -> "Hidden. Turn on to show Koki on top of other apps."
    }

    CompositionLocalProvider(LocalHapticEnabled provides haptic) {
        KokiBackground {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    KokiTopBar(
                        title = "Settings",
                        subtitle = "Everything Koki can do",
                        onBack = { nav.popBackStack() }
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "companion") {
                            SectionPanel("Companion", tint = p.accent) {
                                SettingRow(
                                    title = "Floating companion",
                                    description = companionSubtitle,
                                    trailing = { KokiSwitch(floating, vm::setFloating) }
                                )
                                if (!status.overlay) {
                                    Spacer(Modifier.height(8.dp))
                                    GlassButton(
                                        text = "Grant display-over-other-apps access",
                                        onClick = { nav.navigate("permissions") },
                                        modifier = Modifier.fillMaxWidth(),
                                        tint = p.accent
                                    )
                                }
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                AnimationIntensityRow(anim, vm::setAnimIntensity)
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Haptic feedback",
                                    description = "Light vibration on task actions and controls.",
                                    trailing = { KokiSwitch(haptic, vm::setHaptic) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("Start position", style = MaterialTheme.typography.titleSmall, color = p.ink)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Top places Koki below the status bar or display cutout. Edges keep Koki clear of other apps.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )
                                Spacer(Modifier.height(8.dp))
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassChip("Top", companionAnchor == "top", { vm.setCompanionAnchor("top") })
                                    GlassChip("Left", companionAnchor == "left", { vm.setCompanionAnchor("left") })
                                    GlassChip("Right", companionAnchor == "right", { vm.setCompanionAnchor("right") })
                                    GlassButton("Reset", vm::resetCompanionPosition)
                                }
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                Spacer(Modifier.height(2.dp))
                                Text("Companion size", style = MaterialTheme.typography.titleSmall, color = p.ink)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Compact is the least obstructive. Large is easier to see and tap.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )
                                Spacer(Modifier.height(8.dp))
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlassChip("Compact", companionSize == "compact", { vm.setCompanionSize("compact") })
                                    GlassChip("Standard", companionSize == "standard", { vm.setCompanionSize("standard") })
                                    GlassChip("Large", companionSize == "large", { vm.setCompanionSize("large") })
                                }
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Tuck at the edge",
                                    description = "Drag Koki fully to an edge to tuck it away. Tap the visible edge handle to restore it.",
                                    trailing = { KokiSwitch(companionTuckAtEdge, vm::setCompanionTuckAtEdge) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Companion bell",
                                    description = "Optional alert sound when a task becomes due.",
                                    trailing = { KokiSwitch(bellEnabled, vm::setCompanionBellEnabled) }
                                )
                                if (bellEnabled) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Volume", style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
                                    Slider(value = bellVolume / 100f, onValueChange = { vm.setCompanionBellVolume((it * 100).roundToInt()) })
                                    GlassDivider(Modifier.padding(vertical = 8.dp))
                                    SettingRow(
                                        title = "Bell policy",
                                        description = if (bellPolicy == "each") "Play on every due alert." else "Play once per alert episode.",
                                        trailing = { GlassButton(if (bellPolicy == "each") "Each" else "Once", { vm.setCompanionBellPolicy(if (bellPolicy == "each") "once" else "each") }) }
                                    )
                                }
                            }
                        }

                        item(key = "gaming") {
                            SectionPanel("Gaming mode") {
                                SettingRow(
                                    title = "Gaming mode",
                                    description = "Hides the companion and sends a 5-step notification sequence: at due time, +2, +5, +10 and +20 minutes.",
                                    trailing = { KokiSwitch(gaming, vm::setGaming) }
                                )
                                if (gaming) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Gaming mode is on. The companion and floating panel stay hidden, and reminder notifications open the task when tapped.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.accent
                                    )
                                }
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Pause during games automatically",
                                    description = "Optional. Uses Usage access to notice when a game is in front. Manual Gaming mode always works without it.",
                                    trailing = { KokiSwitch(autoDetect, vm::setAutoGameDetect) }
                                )
                                if (autoDetect && !status.usageAccess) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Usage access is off, so automatic detection is not running yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.warning
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    GlassButton(
                                        text = "Grant usage access",
                                        onClick = { nav.navigate("permissions") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        item(key = "reminders") {
                            SectionPanel("Reminders") {
                                SettingRow(
                                    title = "Reminder sound",
                                    description = "Off switches reminders to a silent notification channel.",
                                    trailing = { KokiSwitch(reminderSound, vm::setReminderSound) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Default snooze",
                                    description = "Preselected snooze length for new tasks.",
                                    trailing = { GlassButton(TimeFormat.duration(defaultSnooze), { showSnoozeDialog = true }) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Quiet hours",
                                    description = "Hold reminders during this window and deliver them when it ends.",
                                    trailing = { KokiSwitch(quiet, vm::setQuietEnabled) }
                                )
                                if (quiet) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        EditorPickerField(
                                            label = "Starts",
                                            value = QuietHours.formatMinute(quietStart),
                                            icon = Icons.Rounded.Bedtime,
                                            onClick = { editQuietStart = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                        EditorPickerField(
                                            label = "Ends",
                                            value = QuietHours.formatMinute(quietEnd),
                                            icon = Icons.Rounded.WbSunny,
                                            onClick = { editQuietEnd = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Times use the 24-hour clock. Wrapping past midnight is supported.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.inkMuted
                                    )
                                }
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Exact alarms",
                                    description = if (status.exactAlarms) "Allowed. Reminders fire at the exact minute." else "Off. Reminders use inexact delivery and may arrive a few minutes late.",
                                    trailing = {
                                        if (status.exactAlarms) StatusBadge("Allowed", ok = true)
                                        else GlassButton("Fix", { nav.navigate("permissions") }, tint = p.warning)
                                    }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Notifications",
                                    description = if (status.notifications) "Allowed." else "Off. Koki cannot alert you outside the app.",
                                    trailing = {
                                        if (status.notifications) StatusBadge("Allowed", ok = true)
                                        else GlassButton("Fix", { nav.navigate("permissions") }, tint = p.danger)
                                    }
                                )
                            }
                        }

                        item(key = "data") {
                            SectionPanel("Data") {
                                SettingRow(
                                    title = "Export backup",
                                    description = "Save every task and history entry to a JSON file.",
                                    trailing = { GlassButton("Export", { exportLauncher.launch("koki-backup-${LocalDate.now()}.json") }) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Restore backup",
                                    description = "Import a Koki JSON file. Replaces current tasks.",
                                    trailing = { GlassButton("Restore", { importLauncher.launch(arrayOf("*/*")) }) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "History",
                                    description = "Completed and dismissed tasks.",
                                    trailing = { GlassButton("Open", { nav.navigate("history") }) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "Permission centre",
                                    description = "Check access and see what is restricted.",
                                    trailing = { GlassButton("Open", { nav.navigate("permissions") }) }
                                )
                                GlassDivider(Modifier.padding(vertical = 8.dp))
                                SettingRow(
                                    title = "About & privacy",
                                    description = "Version, privacy and data handling.",
                                    trailing = { GlassButton("Open", { nav.navigate("about") }) }
                                )
                            }
                        }

                        item(key = "footer") {
                            Text(
                                "Koki ${BuildConfig.VERSION_NAME} · All data stays on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkFaint,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
    }

    if (editQuietStart) {
        KokiTimePickerDialog(
            initialMillis = quietStartMillis,
            onDismiss = { editQuietStart = false },
            onPick = { hour, minute -> vm.setQuietStart(hour * 60 + minute) }
        )
    }
    if (editQuietEnd) {
        KokiTimePickerDialog(
            initialMillis = quietEndMillis,
            onDismiss = { editQuietEnd = false },
            onPick = { hour, minute -> vm.setQuietEnd(hour * 60 + minute) }
        )
    }
    if (showSnoozeDialog) {
        AlertDialog(
            onDismissRequest = { showSnoozeDialog = false },
            containerColor = p.backgroundAlt,
            titleContentColor = p.ink,
            textContentColor = p.inkMuted,
            title = { Text("Default snooze length") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SNOOZE_OPTIONS.forEach { mins ->
                        GlassChip(
                            text = TimeFormat.duration(mins),
                            selected = defaultSnooze == mins,
                            onClick = {
                                vm.setDefaultSnooze(mins)
                                showSnoozeDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSnoozeDialog = false }) { Text("Close", color = p.accent) }
            }
        )
    }
    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = p.backgroundAlt,
            titleContentColor = p.ink,
            textContentColor = p.inkMuted,
            title = { Text("Restore backup?") },
            text = { Text("This replaces all current tasks with the tasks in the backup file. Koki rebuilds the reminders afterwards.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.restoreBackup(uri, replace = true)
                    pendingRestore = null
                }) { Text("Restore", color = p.accent) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Cancel", color = p.inkMuted) }
            }
        )
    }
}

@Composable
private fun SectionPanel(
    title: String,
    tint: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tint = tint,
        contentPadding = PaddingValues(16.dp)
    ) {
        KokiSectionLabel(title)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun SettingRow(
    title: String,
    description: String? = null,
    trailing: @Composable () -> Unit
) {
    val p = Koki.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
            }
        }
        trailing()
    }
}

@Composable
private fun AnimationIntensityRow(value: Int, onCommit: (Int) -> Unit) {
    val p = Koki.palette
    var slider by remember(value) { mutableFloatStateOf(value.coerceIn(0, 100) / 100f) }
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Animation intensity", style = MaterialTheme.typography.titleSmall, color = p.ink)
                Text(
                    "Controls how much Koki moves, in the app and in the floating companion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted
                )
            }
            Text("${(slider * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = p.accent)
        }
        Slider(
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = { onCommit((slider * 100).roundToInt()) },
            valueRange = 0f..1f,
            colors = kokiSliderColors()
        )
    }
}
