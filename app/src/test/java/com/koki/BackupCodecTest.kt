package com.koki

import com.google.common.truth.Truth.assertThat
import com.koki.backup.BackupCodec
import com.koki.backup.BackupException
import com.koki.data.local.RECURRENCE_NONE
import com.koki.data.local.RECURRENCE_WEEKLY
import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupCodecTest {

    @Test
    fun roundTripPreservesTaskData() {
        val exportedAt = 1_700_000_000_000L
        val tasks = listOf(
            Task(
                id = 3,
                title = "Pay rent",
                notes = "Bank transfer",
                category = "Personal",
                dueAt = 1_800_000_000_000L,
                recurrence = RECURRENCE_WEEKLY,
                recurrenceInterval = 2,
                reminderMinutes = "60,0",
                snoozeMinutes = 30,
                status = STATUS_PENDING,
                createdAt = 1_600_000_000_000L,
                completedAt = 0
            ),
            Task(
                id = 4,
                title = "Old task",
                dueAt = 1_500_000_000_000L,
                status = STATUS_COMPLETED,
                completedAt = 1_500_000_100_000L
            )
        )
        val json = BackupCodec.serialize(tasks, exportedAt)
        assertThat(json).contains("\"format\": 1")
        val parsed = BackupCodec.parse(json, now = 1_900_000_000_000L)
        assertThat(parsed).hasSize(2)

        val first = parsed[0]
        assertThat(first.id).isEqualTo(0) // restored copies get fresh ids
        assertThat(first.title).isEqualTo("Pay rent")
        assertThat(first.notes).isEqualTo("Bank transfer")
        assertThat(first.category).isEqualTo("Personal")
        assertThat(first.dueAt).isEqualTo(1_800_000_000_000L)
        assertThat(first.recurrence).isEqualTo(RECURRENCE_WEEKLY)
        assertThat(first.recurrenceInterval).isEqualTo(2)
        assertThat(first.reminderMinutes).isEqualTo("60,0")
        assertThat(first.snoozeMinutes).isEqualTo(30)
        assertThat(first.status).isEqualTo(STATUS_PENDING)
        assertThat(first.createdAt).isEqualTo(1_600_000_000_000L)

        val second = parsed[1]
        assertThat(second.status).isEqualTo(STATUS_COMPLETED)
        assertThat(second.completedAt).isEqualTo(1_500_000_100_000L)
    }

    @Test
    fun invalidFieldsAreSanitizedOrSkipped() {
        val json = """
            {
              "app": "Koki",
              "tasks": [
                {"title": "  Good  ", "dueAt": 1000, "recurrence": "HOURLY", "category": "Alien", "status": "WEIRD", "reminderMinutes": "bad", "snoozeMinutes": -5},
                {"title": "", "dueAt": 1000},
                {"title": "No due", "dueAt": 0},
                "not an object"
              ]
            }
        """.trimIndent()
        val parsed = BackupCodec.parse(json, now = 5000L)
        assertThat(parsed).hasSize(1)
        val t = parsed.single()
        assertThat(t.title).isEqualTo("Good")
        assertThat(t.recurrence).isEqualTo(RECURRENCE_NONE)
        assertThat(t.category).isEqualTo("General")
        assertThat(t.status).isEqualTo(STATUS_PENDING)
        assertThat(t.reminderMinutes).isEqualTo("0")
        assertThat(t.snoozeMinutes).isEqualTo(1)
    }

    @Test
    fun emptyTaskListIsAValidBackup() {
        val json = BackupCodec.serialize(emptyList(), 123L)
        assertThat(BackupCodec.parse(json, 456L)).isEmpty()
    }

    @Test
    fun brokenOrForeignFilesAreRejected() {
        assertThrows(BackupException::class.java) { BackupCodec.parse("not json") }
        assertThrows(BackupException::class.java) { BackupCodec.parse("{\"hello\": \"world\"}") }
        assertThrows(BackupException::class.java) {
            BackupCodec.parse("{\"tasks\": [{\"title\": \"\", \"dueAt\": 0}]}")
        }
    }
}
