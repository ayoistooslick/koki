package com.koki

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.koki.data.local.AppDatabase
import com.koki.data.local.RECURRENCE_WEEKLY
import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.Task
import com.koki.data.repository.TaskRepository
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class TaskPersistenceTest {

    private val dbName = "koki-persistence-test.db"

    @Test
    fun taskFieldsSurviveDatabaseCloseAndReopen() = runBlocking {
        val app: Application = ApplicationProvider.getApplicationContext()
        app.deleteDatabase(dbName)

        var db = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        var repo = TaskRepository(db.taskDao())

        val pendingId = repo.add(
            Task(
                title = "Persistent task",
                notes = "Line one\nLine two",
                category = "Work",
                dueAt = 1_800_000_000_000L,
                recurrence = RECURRENCE_WEEKLY,
                recurrenceInterval = 2,
                reminderMinutes = "30,0",
                snoozeMinutes = 15,
                status = "PENDING"
            )
        )
        val doneId = repo.add(Task(title = "Finished task", dueAt = 1_700_000_000_000L))
        assertThat(repo.completeAtomic(doneId, 1_700_000_005_000L)).isTrue()
        db.close()

        // Reopen: this is what happens after the app process is killed and restarted.
        db = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        repo = TaskRepository(db.taskDao())

        val restored = repo.get(pendingId)!!
        assertThat(restored.title).isEqualTo("Persistent task")
        assertThat(restored.notes).isEqualTo("Line one\nLine two")
        assertThat(restored.category).isEqualTo("Work")
        assertThat(restored.dueAt).isEqualTo(1_800_000_000_000L)
        assertThat(restored.recurrence).isEqualTo(RECURRENCE_WEEKLY)
        assertThat(restored.recurrenceInterval).isEqualTo(2)
        assertThat(restored.reminderMinutes).isEqualTo("30,0")
        assertThat(restored.snoozeMinutes).isEqualTo(15)
        assertThat(restored.status).isEqualTo("PENDING")

        val finished = repo.get(doneId)!!
        assertThat(finished.status).isEqualTo(STATUS_COMPLETED)
        assertThat(finished.completedAt).isEqualTo(1_700_000_005_000L)
        assertThat(repo.pending()).hasSize(1)

        db.close()
        app.deleteDatabase(dbName)
        Unit
    }
}
