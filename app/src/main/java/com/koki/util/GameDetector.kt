package com.koki.util

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * Shared in-process state. The reminder planner reads the auto-detected game
 * state so that reminders switch to the gaming notification sequence while a
 * game is in front, even when manual gaming mode is off.
 */
object GameState {
    @Volatile
    var gameForeground: Boolean = false
}

object GameDetector {
    /**
     * Looks at the most recent foreground activity from UsageEvents and reports
     * whether it belongs to an app whose Play/package category is GAME.
     * Returns false when usage access is not granted. Never throws.
     */
    fun isGameInForeground(ctx: Context, windowMillis: Long = 60_000L): Boolean {
        if (!PermissionChecker.usageAccessGranted(ctx)) return false
        return try {
            val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val events = usm.queryEvents(end - windowMillis, end) ?: return false
            val event = UsageEvents.Event()
            var lastPackage: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    lastPackage = event.packageName
                }
            }
            val pkg = lastPackage ?: return false
            if (pkg == ctx.packageName) return false
            val info = ctx.packageManager.getApplicationInfo(pkg, 0)
            info.category == ApplicationInfo.CATEGORY_GAME
        } catch (_: Exception) {
            false
        }
    }
}
