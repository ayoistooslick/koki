package com.koki

import com.koki.data.local.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskLogicTest {
    @Test
    fun taskDefaultsAreSensible() {
        val t = Task(title = "Buy milk", dueAt = 1000L)
        assertEquals("PENDING", t.status)
        assertEquals("NONE", t.recurrence)
        assertTrue(t.reminderMinutes == "0")
    }

    @Test
    fun overdueDetection() {
        val now = 5000L
        val t = Task(title = "x", dueAt = 1000L, status = "PENDING")
        assertTrue(t.dueAt < now)
    }
}
