package com.koki.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.koki.data.prefs.SettingsRepository
import com.koki.util.PermissionChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the floating companion service lifecycle. The overlay is only started
 * when it can actually be drawn: floating is enabled, gaming mode is off and
 * overlay permission is granted. [running] reflects the real service state.
 */
@Singleton
class CompanionController @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()
    private var initialized = false

    /** Called once from [com.koki.KokiApp]. */
    fun init() {
        if (initialized) return
        initialized = true

        // Gaming mode changes which reminder sequence is scheduled.
        scope.launch {
            var previous: Boolean? = null
            settings.gamingMode.collectLatest { gaming ->
                if (previous != null && previous != gaming) {
                    scheduler.rescheduleAll()
                }
                previous = gaming
            }
        }

        // Companion visibility follows the settings and the overlay permission.
        scope.launch {
            combine(settings.floatingEnabled, settings.gamingMode) { floating, gaming -> floating to gaming }
                .collectLatest { syncNow() }
        }
    }

    fun markRunning(value: Boolean) {
        _running.value = value
        try {
            TileService.requestListeningState(ctx, ComponentName(ctx, KokiTileService::class.java))
        } catch (_: Exception) {
        }
    }

    fun sync() {
        scope.launch { syncNow() }
    }

    private suspend fun syncNow() {
        val snap = settings.snapshot()
        val canOverlay = PermissionChecker.overlayGranted(ctx)
        if (snap.floatingEnabled && !snap.gamingMode && canOverlay) {
            start()
        } else {
            stop()
        }
    }

    fun start() {
        if (!PermissionChecker.overlayGranted(ctx)) return
        val intent = Intent(ctx, FloatingCompanionService::class.java).setAction(FloatingCompanionService.ACTION_SHOW)
        try {
            ContextCompat.startForegroundService(ctx, intent)
        } catch (_: Exception) {
            // Android may block background foreground-service starts. The next
            // foreground sync (or the Quick Settings tile) starts it again.
        }
    }

    fun stop() {
        try {
            ctx.stopService(Intent(ctx, FloatingCompanionService::class.java))
        } catch (_: Exception) {
        }
    }
}
