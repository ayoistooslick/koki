package com.koki

import com.koki.domain.QuietHours
import com.koki.domain.QuietWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class QuietHoursTest {
    private val utc = ZoneOffset.UTC
    private fun t(iso: String): Long = Instant.parse(iso).toEpochMilli()

    @Test
    fun disabledWindowIsNeverQuiet() {
        val window = QuietWindow(enabled = false, startMinute = 22 * 60, endMinute = 7 * 60)
        assertFalse(QuietHours.isQuiet(23 * 60, window))
        assertEquals(t("2026-01-10T23:00:00Z"), QuietHours.endOfQuietOrSame(t("2026-01-10T23:00:00Z"), window, utc))
    }

    @Test
    fun sameStartAndEndMeansDisabled() {
        assertFalse(QuietHours.isQuiet(12 * 60, QuietWindow(true, 60, 60)))
    }

    @Test
    fun windowInsideOneDay() {
        val window = QuietWindow(true, 13 * 60, 15 * 60)
        assertFalse(QuietHours.isQuiet(12 * 60 + 59, window))
        assertTrue(QuietHours.isQuiet(13 * 60, window))
        assertTrue(QuietHours.isQuiet(14 * 60 + 59, window))
        assertFalse(QuietHours.isQuiet(15 * 60, window))
    }

    @Test
    fun windowCrossingMidnight() {
        val window = QuietWindow(true, 22 * 60, 7 * 60)
        assertTrue(QuietHours.isQuiet(22 * 60, window))
        assertTrue(QuietHours.isQuiet(23 * 60 + 59, window))
        assertTrue(QuietHours.isQuiet(0, window))
        assertTrue(QuietHours.isQuiet(6 * 60 + 59, window))
        assertFalse(QuietHours.isQuiet(7 * 60, window))
        assertFalse(QuietHours.isQuiet(21 * 60 + 59, window))
    }

    @Test
    fun endOfQuietSameDayForPostMidnightTime() {
        val window = QuietWindow(true, 22 * 60, 7 * 60)
        val trigger = t("2026-01-11T02:30:00Z")
        assertEquals(t("2026-01-11T07:00:00Z"), QuietHours.endOfQuietOrSame(trigger, window, utc))
    }

    @Test
    fun endOfQuietNextDayForBeforeMidnightTime() {
        val window = QuietWindow(true, 22 * 60, 7 * 60)
        val trigger = t("2026-01-10T23:00:00Z")
        assertEquals(t("2026-01-11T07:00:00Z"), QuietHours.endOfQuietOrSame(trigger, window, utc))
    }

    @Test
    fun nonQuietTimeIsReturnedUnchanged() {
        val window = QuietWindow(true, 22 * 60, 7 * 60)
        val trigger = t("2026-01-10T12:00:00Z")
        assertEquals(trigger, QuietHours.endOfQuietOrSame(trigger, window, utc))
    }

    @Test
    fun formattingWrapsAndPads() {
        assertEquals("22:00", QuietHours.formatMinute(22 * 60))
        assertEquals("07:05", QuietHours.formatMinute(7 * 60 + 5))
        assertEquals("00:00", QuietHours.formatMinute(24 * 60))
    }
}
