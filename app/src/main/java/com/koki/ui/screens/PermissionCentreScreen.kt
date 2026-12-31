package com.koki.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.koki.ui.components.GlassButton
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.KokiTopBar
import com.koki.ui.components.StatusBadge
import com.koki.ui.theme.Koki
import com.koki.ui.viewmodel.PermissionViewModel
import com.koki.util.PermissionStatus

@Composable
fun PermissionCentreScreen(nav: NavController, vm: PermissionViewModel = hiltViewModel()) {
    val p = Koki.palette
    val context = LocalContext.current
    val status by vm.status.collectAsState()
    val running by vm.companionRunning.collectAsState()
    val floatingEnabled by vm.floatingEnabled.collectAsState()

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refresh()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    fun allowOverlay() {
        launchSettings(
            context,
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        )
    }

    fun allowExact() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            launchSettings(
                context,
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
            )
        }
    }

    fun allowUsage() {
        launchSettings(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    KokiBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            KokiTopBar(
                title = "Permission centre",
                subtitle = "What Koki can and cannot do",
                onBack = { nav.popBackStack() }
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryPanel(
                    status = status,
                    running = running,
                    floatingEnabled = floatingEnabled
                )

                KokiSectionLabel("Access", Modifier.padding(start = 4.dp, top = 4.dp))

                PermissionCard(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    why = "Koki needs this to show reminders with Done, Snooze and Dismiss actions outside the app.",
                    impact = "Reminders cannot alert you when Koki is closed. The floating companion can still react if overlay access is on.",
                    granted = status.notifications,
                    actionLabel = if (status.notifications) "Manage" else "Allow",
                    onAction = {
                        if (status.notifications) openNotificationSettings(context) else allowNotifications()
                    }
                )

                PermissionCard(
                    icon = Icons.Rounded.Layers,
                    title = "Display over other apps",
                    why = "Shows the floating companion and its task panel on top of other apps.",
                    impact = "The companion cannot be shown and stays paused. Reminders fall back to notifications.",
                    granted = status.overlay,
                    actionLabel = if (status.overlay) "Manage" else "Allow",
                    onAction = { allowOverlay() }
                )

                PermissionCard(
                    icon = Icons.Rounded.Alarm,
                    title = "Exact alarms",
                    why = "Lets Koki deliver reminders at the exact minute, even in battery saving mode.",
                    impact = "Reminders use inexact alarms and may arrive a few minutes late. Koki never claims exact delivery in this state.",
                    granted = status.exactAlarms,
                    notNeeded = Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
                    actionLabel = if (status.exactAlarms) "Manage" else "Allow",
                    onAction = { allowExact() }
                )

                PermissionCard(
                    icon = Icons.Rounded.Timer,
                    title = "Usage access (optional)",
                    why = "Lets Koki notice when a game is in front of the companion, so it can hide and use the gaming notification sequence. Koki only reads the current front app while the companion is on screen.",
                    impact = "Automatic game detection stays off. Manual Gaming mode in Settings still works.",
                    granted = status.usageAccess,
                    actionLabel = if (status.usageAccess) "Manage" else "Allow",
                    onAction = { allowUsage() }
                )

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tint = p.accent,
                    contentPadding = PaddingValues(15.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = p.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Koki never asks for contacts, location, camera, microphone or network access. Status is checked again every time you come back from Android settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPanel(status: PermissionStatus, running: Boolean, floatingEnabled: Boolean) {
    val p = Koki.palette
    val companionLine = when {
        !floatingEnabled -> "Floating companion is switched off."
        !status.overlay -> "Companion is paused because overlay access is off."
        running -> "Floating companion is active on screen."
        else -> "Floating companion is starting or paused by Gaming mode."
    }
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        tint = if (status.coreComplete) p.accent else p.warning
    ) {
        Text(
            if (status.coreComplete) "Core reminders are ready" else "Some features are restricted",
            style = MaterialTheme.typography.titleLarge,
            color = p.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (status.coreComplete) "Notifications, the floating companion and exact alarms are allowed."
            else "Koki shows below which features work and which are limited by missing access.",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkMuted
        )
        Spacer(Modifier.height(10.dp))
        SummaryBadge("Notifications", status.notifications)
        Spacer(Modifier.height(6.dp))
        SummaryBadge("Overlay", status.overlay)
        Spacer(Modifier.height(6.dp))
        SummaryBadge("Exact alarms", status.exactAlarms || Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
        Spacer(Modifier.height(6.dp))
        SummaryBadge("Usage access (optional)", status.usageAccess, optional = true)
        Spacer(Modifier.height(10.dp))
        Text(companionLine, style = MaterialTheme.typography.bodySmall, color = p.ink)
    }
}

@Composable
private fun SummaryBadge(label: String, granted: Boolean, optional: Boolean = false) {
    val p = Koki.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = p.ink, modifier = Modifier.weight(1f))
        if (optional && !granted) {
            StatusBadge("Optional · off", neutral = true)
        } else {
            StatusBadge(if (granted) "Allowed" else "Off", ok = granted)
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    why: String,
    impact: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    notNeeded: Boolean = false
) {
    val p = Koki.palette
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tint = if (granted || notNeeded) p.accent else p.warning,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
                Spacer(Modifier.height(4.dp))
                Text(why, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
            }
            Spacer(Modifier.width(10.dp))
            when {
                notNeeded -> StatusBadge("Not needed", neutral = true)
                granted -> StatusBadge("Allowed", ok = true)
                else -> StatusBadge("Off")
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (granted || notNeeded) "Working as expected." else impact,
            style = MaterialTheme.typography.bodySmall,
            color = if (granted || notNeeded) p.inkMuted else p.warning
        )
        if (!notNeeded) {
            Spacer(Modifier.height(10.dp))
            GlassButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                tint = if (granted) p.ink else p.accent
            )
        }
    }
}
