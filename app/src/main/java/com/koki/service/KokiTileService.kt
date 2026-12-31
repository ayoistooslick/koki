package com.koki.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.koki.MainActivity
import com.koki.R
import com.koki.di.ReceiverEntryPoint
import com.koki.util.PermissionChecker
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking

/** Quick Settings tile: shows the real companion state and toggles the overlay. */
class KokiTileService : TileService() {

    private fun entryPoint(): ReceiverEntryPoint =
        EntryPointAccessors.fromApplication(applicationContext, ReceiverEntryPoint::class.java)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val ep = entryPoint()
        val snap = runBlocking { ep.settings().snapshot() }
        val overlay = PermissionChecker.overlayGranted(this)
        val active = snap.floatingEnabled && !snap.gamingMode && overlay && ep.companionController().running.value
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Koki"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                snap.gamingMode -> "Gaming mode"
                !overlay -> "Needs overlay access"
                active -> "Companion on"
                else -> "Companion off"
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        unlockAndRun { handleTileClick() }
    }

    private fun handleTileClick() {
        val ep = entryPoint()
        val snap = runBlocking { ep.settings().snapshot() }
        val overlay = PermissionChecker.overlayGranted(this)
        if (!overlay || snap.gamingMode) {
            val route = when {
                !overlay -> MainActivity.ROUTE_PERMISSIONS
                else -> MainActivity.ROUTE_SETTINGS
            }
            openRoute(route)
            return
        }
        runBlocking { ep.settings().setFloatingEnabled(!snap.floatingEnabled) }
        ep.companionController().sync()
        // Optimistic tile update; the service state also triggers a refresh.
        qsTile?.let { tile ->
            val turningOn = !snap.floatingEnabled
            tile.state = if (turningOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.updateTile()
        }
    }

    private fun openRoute(route: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_ROUTE, route)
        }
        val pi = PendingIntent.getActivity(
            this, 8000, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
