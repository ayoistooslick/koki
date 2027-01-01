package com.koki.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.koki.BuildConfig
import com.koki.ui.components.GlassPanel
import com.koki.ui.components.KokiBackground
import com.koki.ui.components.KokiMark
import com.koki.ui.components.KokiSectionLabel
import com.koki.ui.components.KokiTopBar
import com.koki.ui.theme.Koki

@Composable
fun AboutScreen(nav: NavController) {
    val p = Koki.palette
    KokiBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            KokiTopBar(title = "About & privacy", subtitle = "Koki ${BuildConfig.VERSION_NAME}", onBack = { nav.popBackStack() })
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassPanel(Modifier.fillMaxWidth(), tint = p.accent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KokiMark(size = 54.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("Koki", style = MaterialTheme.typography.headlineMedium, color = p.ink)
                            Text(
                                "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkMuted
                            )
                            Text(
                                "A small companion for big days.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.accent
                            )
                        }
                    }
                }

                GlassPanel(Modifier.fillMaxWidth()) {
                    KokiSectionLabel("Privacy")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Everything Koki knows stays on this device. Tasks and settings live in a local database and local preferences. There is no account, no cloud sync, no analytics, no advertising and no network permission. Koki does not collect or send any personal data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.ink
                    )
                }

                GlassPanel(Modifier.fillMaxWidth()) {
                    KokiSectionLabel("Permissions and why Koki asks")
                    Spacer(Modifier.height(8.dp))
                    AboutLine("Notifications", "Reminder alerts with Done, Snooze and Dismiss actions.")
                    AboutLine("Display over other apps", "The floating companion and its task panel. Optional.")
                    AboutLine("Exact alarms", "Deliver reminders on time. Without it Koki falls back to inexact alarms.")
                    AboutLine("Usage access", "Optional automatic game detection. Koki only checks the current front app while the companion is visible.")
                }

                GlassPanel(Modifier.fillMaxWidth()) {
                    KokiSectionLabel("Character")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Koki is an original creature rendered in real time with the Filament 3D engine from a rigged glTF model generated for this app. The model has physically based materials, skeletal animation and twelve expression clips: idle, curious, happy, greeting, thinking, sleeping, sad, alert, angry, urgent, dragging and completed. A matching Compose Canvas renderer takes over automatically if a device cannot create the 3D renderer. No third-party characters, franchise assets or paid animation services are used.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.ink
                    )
                }

                GlassPanel(Modifier.fillMaxWidth()) {
                    KokiSectionLabel("Built with")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Kotlin, Jetpack Compose, Material 3, Filament (real-time 3D), Room, DataStore, Hilt, WorkManager and AlarmManager. These open-source libraries are used under their own licenses (Apache 2.0 and BSD).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.ink
                    )
                }

                GlassPanel(Modifier.fillMaxWidth()) {
                    KokiSectionLabel("Reminder honesty")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Android can delay or block reminders when battery optimisation, Do Not Disturb, notification permission or exact alarm access restrict them. Koki shows permission status in the Permission centre and never claims guaranteed delivery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.ink
                    )
                }

                Text(
                    "Made with care for calmer days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkFaint,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AboutLine(title: String, body: String) {
    val p = Koki.palette
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = p.ink)
        Text(body, style = MaterialTheme.typography.bodySmall, color = p.inkMuted)
    }
}
