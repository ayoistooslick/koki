package com.koki.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.koki.character.KokiAvatar
import com.koki.character.KokiCharacterState
import com.koki.ui.components.GlassButton
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiMark
import com.koki.ui.components.KokiPrimaryButton
import com.koki.ui.components.StatusBadge
import com.koki.ui.theme.Koki
import com.koki.ui.viewmodel.OnboardingViewModel
import com.koki.util.PermissionStatus

@Composable
fun OnboardingScreen(onDone: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val p = Koki.palette
    val context = LocalContext.current
    val status by vm.permissionStatus.collectAsState()
    var page by rememberSaveable { mutableIntStateOf(0) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refreshPermissions()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openOverlay() {
        launchSettings(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
    }

    fun openExact() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            launchSettings(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
        }
    }

    fun openUsage() {
        launchSettings(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    KokiBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KokiMark(size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "KOKI",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { vm.finish(onDone) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("onboarding_skip")
                ) {
                    Text("Skip", color = p.inkMuted, style = MaterialTheme.typography.labelLarge)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (index <= page) p.accent else p.fieldBorder)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "onboardingPage"
            ) { step ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp)
                ) {
                    when (step) {
                        0 -> WelcomePage(onNext = { page = 1 })
                        1 -> RemindersPage(
                            status = status,
                            onAllowNotifications = { requestNotifications() },
                            onAllowExact = { openExact() },
                            onBack = { page = 0 },
                            onNext = { page = 2 }
                        )
                        2 -> CompanionPage(
                            status = status,
                            onAllow = { openOverlay() },
                            onBack = { page = 1 },
                            onNext = { page = 3 }
                        )
                        else -> GamesPage(
                            status = status,
                            onAllow = { openUsage() },
                            onBack = { page = 2 },
                onFinish = { vm.finish(onDone) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PageHeader(
    title: String,
    body: String,
    icon: ImageVector? = null,
    character: KokiCharacterState? = null
) {
    val p = Koki.palette
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        if (character != null) {
            Box(
                Modifier
                    .size(190.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                p.accent.copy(alpha = if (p.isDark) 0.20f else 0.16f),
                                p.surface.copy(alpha = 0.9f)
                            )
                        )
                    )
                    .border(1.dp, p.panelBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                KokiAvatar(state = character, size = 166.dp)
            }
        } else if (icon != null) {
            Box(
                Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(p.surface)
                    .border(1.dp, p.panelBorder, RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(p.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(30.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge,
            color = p.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = p.inkMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WelcomePage(onNext: () -> Unit) {
    val p = Koki.palette
    Column(Modifier.fillMaxWidth()) {
        PageHeader(
            title = "Meet Koki",
            body = "A small companion that lives on your screen, remembers what matters and gently nudges you when it is time.",
            character = KokiCharacterState.GREETING
        )
        Spacer(Modifier.height(22.dp))
        GlassPanel(Modifier.fillMaxWidth()) {
            FeatureRow(Icons.Rounded.Layers, "A companion that floats with you", "Tap it for a task panel, drag it to any edge.")
            Spacer(Modifier.height(12.dp))
            FeatureRow(Icons.Rounded.Notifications, "Reminders that follow through", "Done and Snooze work from the app, notifications and panel.")
            Spacer(Modifier.height(12.dp))
            FeatureRow(Icons.Rounded.SportsEsports, "Quiet during games", "Gaming mode steps aside and uses notifications instead.")
        }
        Spacer(Modifier.height(18.dp))
        KokiPrimaryButton("Get started", onNext, Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Text(
            "Next, Koki will ask only for the access it really uses.",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    val p = Koki.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(p.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = p.accent, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
            Text(body, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    notNeeded: Boolean = false,
    allowLabel: String = "Allow",
    onAllow: () -> Unit
) {
    val p = Koki.palette
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
                Spacer(Modifier.height(3.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
            }
            Spacer(Modifier.width(10.dp))
            if (notNeeded) {
                StatusBadge("Not needed", neutral = true)
            } else {
                StatusBadge(if (granted) "Allowed" else "Not granted", ok = granted)
            }
        }
        if (!granted && !notNeeded) {
            Spacer(Modifier.height(10.dp))
            GlassButton(
                text = allowLabel,
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth(),
                tint = p.accent
            )
        }
    }
}

@Composable
private fun RemindersPage(
    status: PermissionStatus,
    onAllowNotifications: () -> Unit,
    onAllowExact: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val p = Koki.palette
    Column(Modifier.fillMaxWidth()) {
        PageHeader(
            title = "Never miss a moment",
            body = "Koki needs two kinds of access for reminders. You stay in control and can change both later.",
            icon = Icons.Rounded.Notifications
        )
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PermissionRow(
                title = "Notifications",
                description = "Shows reminders with Done, Snooze and Dismiss actions, even when Koki is closed.",
                granted = status.notifications,
                onAllow = onAllowNotifications
            )
            PermissionRow(
                title = "Exact alarms",
                description = "Delivers reminders at the right minute, even in battery saving mode. Without it, reminders still work but may be a few minutes late.",
                granted = status.exactAlarms,
                onAllow = onAllowExact
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("Back", onBack, Modifier.weight(1f))
            KokiPrimaryButton("Continue", onNext, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompanionPage(
    status: PermissionStatus,
    onAllow: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val p = Koki.palette
    Column(Modifier.fillMaxWidth()) {
        PageHeader(
            title = "A companion that floats with you",
            body = "Let Koki sit on top of other apps. Tap it for a task panel, drag it, and it snaps to the screen edge.",
            character = KokiCharacterState.CURIOUS
        )
        Spacer(Modifier.height(18.dp))
        PermissionRow(
            title = "Display over other apps",
            description = "Required to show the floating companion. Koki opens this Android settings page for you.",
            granted = status.overlay,
            allowLabel = "Open Android settings",
            onAllow = onAllow
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Optional. Without this access Koki still works and reminders use notifications. You can turn the companion on or off at any time from the top of the home screen.",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkMuted
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("Back", onBack, Modifier.weight(1f))
            KokiPrimaryButton(if (status.overlay) "Continue" else "Not now", onNext, Modifier.weight(1f))
        }
    }
}

@Composable
private fun GamesPage(
    status: PermissionStatus,
    onAllow: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val p = Koki.palette
    Column(Modifier.fillMaxWidth()) {
        PageHeader(
            title = "Quiet during games",
            body = "Optionally, Koki can tell when a game is in front, hide the companion and use the gaming reminder sequence instead.",
            icon = Icons.Rounded.Shield
        )
        Spacer(Modifier.height(20.dp))
        PermissionRow(
            title = "Usage access (optional)",
            description = "Koki only checks which app is in front while the companion is on screen. It never stores what you use.",
            granted = status.usageAccess,
            allowLabel = "Open usage access",
            onAllow = onAllow
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Manual Gaming mode always works without this permission. You can change this later in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = p.inkMuted
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("Back", onBack, Modifier.weight(1f))
            KokiPrimaryButton("Start using Koki", onFinish, Modifier.weight(1f))
        }
    }
}

internal fun launchSettings(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}

internal fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }
    launchSettings(context, intent)
}
