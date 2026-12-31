package com.koki.domain

import com.koki.data.local.RECURRENCE_DAILY
import com.koki.data.local.RECURRENCE_MONTHLY
import com.koki.data.local.RECURRENCE_WEEKLY
import com.koki.data.local.Task
import java.time.Instant
import java.time.ZoneId

object RecurrenceCalculator {
    /**
     * Next due time after [now] for a recurring task, or null for a one-off task.
     * The original local time of day is preserved, including across DST changes.
     */
    fun nextDue(task: Task, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (task.recurrence == com.koki.data.local.RECURRENCE_NONE) return null
        val step = task.recurrenceInterval.coerceAtLeast(1)
        if (step > 3650) return null
        var next = Instant.ofEpochMilli(task.dueAt).atZone(zone)
        // Always advance at least one cycle from the completed occurrence, then
        // keep advancing until the result is in the future. Completing a daily
        // task early (before its due time) therefore schedules the following day.
        var guard = 0
        do {
            next = when (task.recurrence) {
                RECURRENCE_DAILY -> next.plusDays(step.toLong())
                RECURRENCE_WEEKLY -> next.plusWeeks(step.toLong())
                RECURRENCE_MONTHLY -> next.plusMonths(step.toLong())
                else -> return null
            }
            guard++
        } while (next.toInstant().toEpochMilli() <= now && guard < 100_000)
        val result = next.toInstant().toEpochMilli()
        return if (result > now) result else null
    }

    fun label(recurrence: String, interval: Int): String {
        val n = interval.coerceAtLeast(1)
        val unit = when (recurrence) {
            RECURRENCE_DAILY -> if (n == 1) "day" else "days"
            RECURRENCE_WEEKLY -> if (n == 1) "week" else "weeks"
            RECURRENCE_MONTHLY -> if (n == 1) "month" else "months"
            else -> return "Does not repeat"
        }
        return if (n == 1) "Every $unit" else "Every $n $unit"
    }
}
