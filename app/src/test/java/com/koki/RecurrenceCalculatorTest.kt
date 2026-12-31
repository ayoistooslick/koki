package com.koki

import com.koki.data.local.RECURRENCE_DAILY
import com.koki.data.local.RECURRENCE_MONTHLY
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.RECURRENCE_WEEKLY
import com.koki.data.local.Task
import com.koki.domain.RecurrenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class RecurrenceCalculatorTest {

    private val utc = ZoneOffset.UTC
    private fun t(iso: String): Long = Instant.parse(iso).toEpochMilli()

    @Test
    fun nonRecurringTaskHasNoNextOccurrence() {
        val task = Task(title = "Once", dueAt = t("2026-01-10T09:00:00Z"), recurrence = RECURRENCE_NONE)
        assertNull(RecurrenceCalculator.nextDue(task, t("2026-01-10T08:00:00Z"), utc))
    }

    @Test
    fun dailyTaskMovesToNextDay() {
        val due = t("2026-01-10T09:00:00Z")
        val task = Task(title = "Water", dueAt = due, recurrence = RECURRENCE_DAILY)
        assertEquals(t("2026-01-11T09:00:00Z"), RecurrenceCalculator.nextDue(task, t("2026-01-10T09:30:00Z"), utc))
    }

    @Test
    fun dailyTaskSkipsMissedDays() {
        val due = t("2026-01-10T09:00:00Z")
        val task = Task(title = "Water", dueAt = due, recurrence = RECURRENCE_DAILY)
        assertEquals(t("2026-01-15T09:00:00Z"), RecurrenceCalculator.nextDue(task, t("2026-01-15T08:00:00Z"), utc))
        assertEquals(t("2026-01-16T09:00:00Z"), RecurrenceCalculator.nextDue(task, t("2026-01-15T09:00:00Z"), utc))
    }

    @Test
    fun earlyCompletionStillAdvancesOneCycle() {
        val due = t("2026-01-10T09:00:00Z")
        val task = Task(title = "Water", dueAt = due, recurrence = RECURRENCE_DAILY)
        assertEquals(t("2026-01-11T09:00:00Z"), RecurrenceCalculator.nextDue(task, t("2026-01-09T12:00:00Z"), utc))
    }

    @Test
    fun intervalIsRespected() {
        val due = t("2026-01-10T09:00:00Z")
        val every3 = Task(title = "Filter", dueAt = due, recurrence = RECURRENCE_DAILY, recurrenceInterval = 3)
        assertEquals(t("2026-01-13T09:00:00Z"), RecurrenceCalculator.nextDue(every3, t("2026-01-10T10:00:00Z"), utc))
        val biweekly = Task(title = "Pay", dueAt = due, recurrence = RECURRENCE_WEEKLY, recurrenceInterval = 2)
        assertEquals(t("2026-01-24T09:00:00Z"), RecurrenceCalculator.nextDue(biweekly, t("2026-01-10T10:00:00Z"), utc))
    }

    @Test
    fun zeroIntervalIsTreatedAsOne() {
        val due = t("2026-01-10T09:00:00Z")
        val task = Task(title = "Daily", dueAt = due, recurrence = RECURRENCE_DAILY, recurrenceInterval = 0)
        assertEquals(t("2026-01-11T09:00:00Z"), RecurrenceCalculator.nextDue(task, t("2026-01-10T10:00:00Z"), utc))
    }

    @Test
    fun monthlyTaskClampsMonthEnd() {
        val due = t("2026-01-31T09:00:00Z")
        val task = Task(title = "Rent", dueAt = due, recurrence = RECURRENCE_MONTHLY)
        assertEquals(t("2026-02-28T09:00:00Z"), RecurrenceCalculator.nextDue(task, t("2026-02-01T00:00:00Z"), utc))
    }

    @Test
    fun localTimeIsPreservedAcrossDaylightSavingChange() {
        val zone = ZoneId.of("America/New_York")
        // 2026-03-08 is the spring-forward date in New York.
        val dueLocal = java.time.ZonedDateTime.of(2026, 3, 7, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val now = java.time.ZonedDateTime.of(2026, 3, 7, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val task = Task(title = "Standup", dueAt = dueLocal, recurrence = RECURRENCE_DAILY)
        val next = RecurrenceCalculator.nextDue(task, now, zone)!!
        val nextLocal = Instant.ofEpochMilli(next).atZone(zone)
        assertEquals(9, nextLocal.hour)
        assertEquals(8, nextLocal.dayOfMonth)
        assertEquals(3, nextLocal.monthValue)
    }

    @Test
    fun labelTextIsHumanReadable() {
        assertEquals("Does not repeat", RecurrenceCalculator.label(RECURRENCE_NONE, 1))
        assertEquals("Every day", RecurrenceCalculator.label(RECURRENCE_DAILY, 1))
        assertEquals("Every 2 weeks", RecurrenceCalculator.label(RECURRENCE_WEEKLY, 2))
        assertEquals("Every month", RecurrenceCalculator.label(RECURRENCE_MONTHLY, 1))
    }
}
