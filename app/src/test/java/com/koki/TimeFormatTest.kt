package com.koki

import com.koki.util.TimeFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    @Test
    fun relativeTextsCoverMainCases() {
        val now = 1_000_000_000_000L
        assertEquals("Due now", TimeFormat.relative(now, now))
        assertEquals("Due now", TimeFormat.relative(now - 30_000, now))
        assertEquals("in under a minute", TimeFormat.relative(now + 30_000, now))
        assertEquals("in 25 min", TimeFormat.relative(now + 25 * 60_000L, now))
        assertEquals("in 2 hr", TimeFormat.relative(now + 2 * 3_600_000L, now))
        assertEquals("in 2 hr 10 min", TimeFormat.relative(now + (2 * 60 + 10) * 60_000L, now))
        assertEquals("Overdue 10 min", TimeFormat.relative(now - 10 * 60_000L, now))
        assertEquals("Overdue 1 hr 5 min", TimeFormat.relative(now - 65 * 60_000L, now))
        assertEquals("Overdue 2 days", TimeFormat.relative(now - 2 * 86_400_000L, now))
    }

    @Test
    fun durationTexts() {
        assertEquals("5 min", TimeFormat.duration(5))
        assertEquals("1 hr", TimeFormat.duration(60))
        assertEquals("1 hr 30 min", TimeFormat.duration(90))
    }

    @Test
    fun dueSummaryContainsDayAndTime() {
        // Fixed local noon so the result never depends on the wall clock or
        // crosses midnight ("Tomorrow").
        val zone = java.time.ZoneId.of("UTC")
        val noon = java.time.ZonedDateTime.of(2026, 6, 15, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val summary = TimeFormat.dueSummary(noon + 3_600_000, noon, zone)
        assert(summary.contains("Today")) { summary }
        assert(summary.contains("·")) { summary }
        val tomorrow = TimeFormat.dueSummary(noon + 24 * 3_600_000, noon, zone)
        assert(tomorrow.contains("Tomorrow")) { tomorrow }
    }
}
