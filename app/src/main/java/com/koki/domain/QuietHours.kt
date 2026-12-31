package com.koki.domain

import java.time.Instant
import java.time.ZoneId

data class QuietWindow(
    val enabled: Boolean = false,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 7 * 60
)

object QuietHours {
    /** True when the local minute of day is inside the quiet window. Cross-midnight windows are supported. */
    fun isQuiet(minuteOfDay: Int, window: QuietWindow): Boolean {
        if (!window.enabled) return false
        val minute = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((window.startMinute % 1440) + 1440) % 1440
        val end = ((window.endMinute % 1440) + 1440) % 1440
        if (start == end) return false
        return if (start < end) minute in start until end else minute >= start || minute < end
    }

    fun isQuiet(epochMillis: Long, window: QuietWindow, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (!window.enabled) return false
        val local = Instant.ofEpochMilli(epochMillis).atZone(zone)
        return isQuiet(local.hour * 60 + local.minute, window)
    }

    /**
     * Returns the instant at which quiet hours end for the given moment.
     * If the moment is not inside quiet hours, the moment itself is returned.
     */
    fun endOfQuietOrSame(epochMillis: Long, window: QuietWindow, zone: ZoneId = ZoneId.systemDefault()): Long {
        if (!isQuiet(epochMillis, window, zone)) return epochMillis
        val local = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val endMinute = ((window.endMinute % 1440) + 1440) % 1440
        var end = local.toLocalDate().atStartOfDay(zone).plusMinutes(endMinute.toLong())
        if (!end.isAfter(local)) {
            end = local.toLocalDate().plusDays(1).atStartOfDay(zone).plusMinutes(endMinute.toLong())
        }
        return end.toInstant().toEpochMilli()
    }

    fun formatMinute(minuteOfDay: Int): String {
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        val h = m / 60
        val min = m % 60
        return String.format(java.util.Locale.getDefault(), "%02d:%02d", h, min)
    }
}
