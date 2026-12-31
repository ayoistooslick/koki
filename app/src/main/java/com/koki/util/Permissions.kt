package com.koki.util

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class PermissionStatus(
    val notifications: Boolean = false,
    val overlay: Boolean = false,
    val exactAlarms: Boolean = false,
    val usageAccess: Boolean = false
) {
    /** Everything needed for all core reminder features. */
    val coreComplete: Boolean get() = notifications && overlay && exactAlarms
}

object PermissionChecker {
    fun notificationsGranted(ctx: Context): Boolean {
        val runtime = if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        return runtime && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    fun overlayGranted(ctx: Context): Boolean = Settings.canDrawOverlays(ctx)

    fun exactAlarmsGranted(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun usageAccessGranted(ctx: Context): Boolean {
        val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            ctx.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun notificationsChannelBlocked(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.areNotificationsEnabled().not()
    }

    fun status(ctx: Context): PermissionStatus = PermissionStatus(
        notifications = notificationsGranted(ctx),
        overlay = overlayGranted(ctx),
        exactAlarms = exactAlarmsGranted(ctx),
        usageAccess = usageAccessGranted(ctx)
    )
}

@Singleton
class PermissionRepository @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val _status = MutableStateFlow(PermissionChecker.status(ctx))
    val status: StateFlow<PermissionStatus> = _status.asStateFlow()

    fun refresh() {
        _status.value = PermissionChecker.status(ctx)
    }
}
