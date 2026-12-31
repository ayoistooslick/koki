package com.koki

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.koki.data.local.AppDatabase
import com.koki.data.local.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDaoInstrumentedTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertObserveTransitionAndSnooze() = runBlocking {
        val dao = db.taskDao()
        val id = dao.insert(
            Task(
                title = "Device task",
                notes = "Notes",
                category = "Study",
                dueAt = 1_800_000_000_000L,
                reminderMinutes = "10,0",
                snoozeMinutes = 20
            )
        )
        assertThat(id).isGreaterThan(0L)
        assertThat(dao.getPending()).hasSize(1)
        assertThat(dao.observeActive().first().single().title).isEqualTo("Device task")

        // Atomic transition: first succeeds, second is rejected.
        assertThat(dao.transitionFromPending(id, "COMPLETED", 1_700_000_000_000L, 1_700_000_000_000L)).isEqualTo(1)
        assertThat(dao.transitionFromPending(id, "COMPLETED", 1_700_000_000_001L, 1_700_000_000_001L)).isEqualTo(0)
        assertThat(dao.observeActive().first()).isEmpty()
        assertThat(dao.observeHistory().first()).hasSize(1)

        val second = dao.insert(Task(title = "Snooze me", dueAt = 1_800_000_000_000L))
        assertThat(dao.snooze(second, 1_800_000_600_000L, 1_800_000_600_000L, 1_700_000_000_000L)).isEqualTo(1)
        assertThat(dao.getById(second)!!.dueAt).isEqualTo(1_800_000_600_000L)
        dao.deleteById(second)
        assertThat(dao.getById(second)).isNull()
    }
}
