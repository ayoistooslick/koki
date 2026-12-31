package com.koki.domain

import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import java.time.ZoneId

const val MAX_REMINDER_SLOTS = 16

/** Minutes after the due time used for the gaming notification sequence. */
val GAMING_SEQUENCE_MINUTES = listOf(0, 2, 5, 10, 20)

data class ReminderPolicy(
    val gamingMode: Boolean = false,
    val quiet: QuietWindow = QuietWindow()
)

data class PlannedReminder(
    val triggerAt: Long,
    val slot: Int,
    val gaming: Boolean
)

object ReminderPlanner {
    fun parseOffsets(csv: String): List<Int> =
        csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..(60 * 24 * 366) }
            .distinct()
            .sortedDescending()

    /**
     * Builds the complete alarm plan for a task.
     *
     * - Normal mode: one alarm for every configured offset before the due time,
     *   plus an alarm at the due time itself. Duplicate times collapse.
     * - Gaming mode: the fixed sequence at due time, +2, +5, +10 and +20 minutes.
     * - Quiet hours: an alarm that would fire inside quiet hours is moved to the
     *   end of quiet hours. Alarms that collapsed to the same time are merged.
     * - Alarms whose trigger time has already passed are dropped.
     */
    fun plan(
        task: Task,
        now: Long,
        policy: ReminderPolicy,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<PlannedReminder> {
        if (task.status != STATUS_PENDING) return emptyList()

        val raw: List<Pair<Long, Boolean>> = if (policy.gamingMode) {
            GAMING_SEQUENCE_MINUTES
                .map { minutes -> task.dueAt + minutes * 60_000L to true }
        } else {
            val offsets = (parseOffsets(task.reminderMinutes) + 0).distinct().sortedDescending()
            offsets.map { minutes -> task.dueAt - minutes * 60_000L to false }
        }

        val adjusted = raw
            .filter { it.first > now }
            .map { (time, gaming) ->
                val t = if (policy.quiet.enabled) QuietHours.endOfQuietOrSame(time, policy.quiet, zone) else time
                t to gaming
            }
            .filter { it.first > now }
            .sortedBy { it.first }
            .distinctBy { it.first }

        return adjusted
            .take(MAX_REMINDER_SLOTS)
            .mapIndexed { index, (time, gaming) -> PlannedReminder(time, index, gaming) }
    }

    /** Friendly list of the offsets configured on a task, including the due time. */
    fun humanOffsets(csv: String): List<String> {
        val offsets = (parseOffsets(csv) + 0).distinct().sortedDescending()
        return offsets.map { m ->
            when {
                m == 0 -> "At due time"
                m < 60 -> "$m min before"
                m % 1440 == 0 -> "${m / 1440} day${if (m / 1440 > 1) "s" else ""} before"
                m % 60 == 0 -> "${m / 60} hr before"
                else -> "$m min before"
            }
        }
    }

    fun encodeOffsets(offsets: Collection<Int>): String {
        val clean = offsets.filter { it in 0..(60 * 24 * 366) }.distinct().sortedDescending()
        val withDue = if (clean.isEmpty()) listOf(0) else clean
        return withDue.joinToString(",")
    }
}
