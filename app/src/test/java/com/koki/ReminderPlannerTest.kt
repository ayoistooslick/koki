package com.koki

import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import com.koki.domain.GAMING_SEQUENCE_MINUTES
import com.koki.domain.QuietWindow
import com.koki.domain.ReminderPlanner
import com.koki.domain.ReminderPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class ReminderPlannerTest {

    private val zone = ZoneOffset.UTC
    private fun at(iso: String): Long = Instant.parse(iso).toEpochMilli()
    private fun now(iso: String): Long = at(iso)

    @Test
    fun normalTaskPlansDueTimeOnlyByDefault() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Mail", dueAt = due, reminderMinutes = "0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T09:00:00Z"), ReminderPolicy(), zone)
        assertEquals(1, plan.size)
        assertEquals(due, plan[0].triggerAt)
        assertEquals(0, plan[0].slot)
        assertFalse(plan[0].gaming)
    }

    @Test
    fun multipleOffsetsCreateOrderedSlots() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Mail", dueAt = due, reminderMinutes = "30,10,0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T08:00:00Z"), ReminderPolicy(), zone)
        assertEquals(3, plan.size)
        assertEquals(listOf(due - 30 * 60_000L, due - 10 * 60_000L, due), plan.map { it.triggerAt })
        assertEquals(listOf(0, 1, 2), plan.map { it.slot })
        assertTrue(plan.all { !it.gaming })
    }

    @Test
    fun duplicateOffsetsCollapseAndAlwaysIncludeDueTime() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Mail", dueAt = due, reminderMinutes = "10, 10, 0, 0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T08:00:00Z"), ReminderPolicy(), zone)
        assertEquals(listOf(due - 10 * 60_000L, due), plan.map { it.triggerAt })

        val noOffsets = Task(id = 2, title = "Mail", dueAt = due, reminderMinutes = "")
        val plan2 = ReminderPlanner.plan(noOffsets, now("2026-01-10T08:00:00Z"), ReminderPolicy(), zone)
        assertEquals(listOf(due), plan2.map { it.triggerAt })
    }

    @Test
    fun pastTriggersAreDropped() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Mail", dueAt = due, reminderMinutes = "120,30,0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T09:45:00Z"), ReminderPolicy(), zone)
        assertEquals(listOf(due), plan.map { it.triggerAt })
        val planAfterDue = ReminderPlanner.plan(task, now("2026-01-10T10:00:01Z"), ReminderPolicy(), zone)
        assertTrue(planAfterDue.isEmpty())
    }

    @Test
    fun gamingModeUsesFiveStepSequence() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Boss", dueAt = due, reminderMinutes = "60,0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T09:00:00Z"), ReminderPolicy(gamingMode = true), zone)
        assertEquals(GAMING_SEQUENCE_MINUTES.size, plan.size)
        assertEquals(
            GAMING_SEQUENCE_MINUTES.map { due + it * 60_000L },
            plan.map { it.triggerAt }
        )
        assertTrue(plan.all { it.gaming })
        assertEquals(listOf(0, 1, 2, 3, 4), plan.map { it.slot })
    }

    @Test
    fun gamingModeDropsSlotsThatAlreadyPassed() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Boss", dueAt = due)
        val plan = ReminderPlanner.plan(task, now("2026-01-10T10:06:00Z"), ReminderPolicy(gamingMode = true), zone)
        assertEquals(listOf(due + 10 * 60_000L, due + 20 * 60_000L), plan.map { it.triggerAt })
    }

    @Test
    fun quietHoursDeferReminderToQuietEnd() {
        val due = at("2026-01-10T23:00:00Z")
        val quiet = QuietWindow(enabled = true, startMinute = 22 * 60, endMinute = 7 * 60)
        val task = Task(id = 1, title = "Sleep", dueAt = due)
        val plan = ReminderPlanner.plan(task, now("2026-01-10T21:00:00Z"), ReminderPolicy(quiet = quiet), zone)
        assertEquals(1, plan.size)
        assertEquals(at("2026-01-11T07:00:00Z"), plan[0].triggerAt)
    }

    @Test
    fun remindersDeferredIntoQuietEndAreMerged() {
        // Due 07:20, quiet hours end at 07:00. The 06:40 and 06:50 reminders are
        // both inside quiet hours and merge into one at 07:00; 07:20 stays.
        val due = at("2026-01-10T07:20:00Z")
        val quiet = QuietWindow(enabled = true, startMinute = 22 * 60, endMinute = 7 * 60)
        val task = Task(id = 1, title = "Early", dueAt = due, reminderMinutes = "40,30,0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T05:00:00Z"), ReminderPolicy(quiet = quiet), zone)
        assertEquals(2, plan.size)
        assertEquals(at("2026-01-10T07:00:00Z"), plan[0].triggerAt)
        assertEquals(at("2026-01-10T07:20:00Z"), plan[1].triggerAt)
        assertEquals(listOf(0, 1), plan.map { it.slot })
    }

    @Test
    fun remindersOutsideQuietHoursAreNotShifted() {
        val due = at("2026-01-10T12:00:00Z")
        val quiet = QuietWindow(enabled = true, startMinute = 22 * 60, endMinute = 7 * 60)
        val task = Task(id = 1, title = "Lunch", dueAt = due, reminderMinutes = "10,0")
        val plan = ReminderPlanner.plan(task, now("2026-01-10T09:00:00Z"), ReminderPolicy(quiet = quiet), zone)
        assertEquals(listOf(due - 10 * 60_000L, due), plan.map { it.triggerAt })
    }

    @Test
    fun completedTasksHaveNoPlan() {
        val due = at("2026-01-10T10:00:00Z")
        val task = Task(id = 1, title = "Done", dueAt = due, status = STATUS_COMPLETED)
        assertTrue(ReminderPlanner.plan(task, now("2026-01-10T09:00:00Z"), ReminderPolicy(), zone).isEmpty())
        val pending = task.copy(status = STATUS_PENDING)
        assertTrue(ReminderPlanner.plan(pending, now("2026-01-10T09:00:00Z"), ReminderPolicy(), zone).isNotEmpty())
    }

    @Test
    fun offsetsAreEncodedSafely() {
        assertEquals("0", ReminderPlanner.encodeOffsets(emptyList()))
        assertEquals("30,10,0", ReminderPlanner.encodeOffsets(listOf(0, 10, 30, 10)))
        assertTrue(ReminderPlanner.parseOffsets("abc,-5,10, 30").containsAll(listOf(30, 10)))
        assertEquals(listOf("1 day before", "1 hr before", "10 min before", "At due time"),
            ReminderPlanner.humanOffsets("1440,60,10,0"))
    }
}
