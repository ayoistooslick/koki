package com.koki.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormat {
    private fun fmt(pattern: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

    fun time(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(fmt("h:mm a"))

    fun date(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(fmt("EEE, MMM d"))

    fun full(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(fmt("EEE, MMM d · h:mm a"))

    fun longDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).format(fmt("MMMM d, yyyy"))

    fun dayLabel(epochMillis: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
        val d = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return when {
            d == today -> "Today"
            d == today.plusDays(1) -> "Tomorrow"
            d == today.minusDays(1) -> "Yesterday"
            d.year == today.year -> d.format(fmt("EEE, MMM d"))
            else -> d.format(fmt("MMM d, yyyy"))
        }
    }

    /** Short human summary such as "Today · 6:30 PM" or "Fri, Jan 3 · 9:00 AM". */
    fun dueSummary(epochMillis: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String =
        "${dayLabel(epochMillis, now, zone)} · ${time(epochMillis, zone)}"

    /** "in 25 min", "Overdue 10 min", "Due now" or a calendar-like fallback for far dates. */
    fun relative(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        val diff = epochMillis - now
        return when {
            diff in -59_999L..0L -> "Due now"
            diff > 0L && diff < 60_000L -> "in under a minute"
            diff >= 60_000L && diff < 3_600_000L -> "in ${diff / 60_000L} min"
            diff >= 3_600_000L && diff < 86_400_000L -> {
                val h = diff / 3_600_000L
                val m = (diff % 3_600_000L) / 60_000L
                if (m == 0L) "in $h hr" else "in $h hr $m min"
            }
            diff <= -60_000L && diff > -86_400_000L -> {
                val a = -diff
                val h = a / 3_600_000L
                val m = (a % 3_600_000L) / 60_000L
                if (h == 0L) "Overdue ${m.coerceAtLeast(1L)} min" else "Overdue $h hr $m min"
            }
            diff <= -86_400_000L -> {
                val days = (-diff) / 86_400_000L
                "Overdue $days day${if (days > 1L) "s" else ""}"
            }
            else -> dueSummary(epochMillis, now)
        }
    }

    fun duration(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} hr"
        else -> "${minutes / 60} hr ${minutes % 60} min"
    }

    fun snoozeUntilLabel(minutes: Int, now: Long = System.currentTimeMillis()): String {
        val target = now + minutes * 60_000L
        return "Snooze ${duration(minutes)} · ${time(target)}"
    }

    fun startOfDay(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()
}
