package com.koki

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.koki.data.local.AppDatabase
import com.koki.data.local.RECURRENCE_DAILY
import com.koki.data.local.STATUS_COMPLETED
import com.koki.data.local.STATUS_DISMISSED
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.data.repository.TaskRepository
import com.koki.domain.GAMING_SEQUENCE_MINUTES
import com.koki.domain.TaskActionCoordinator
import com.koki.service.CompanionSignals
import com.koki.service.ReminderNotifier
import com.koki.service.ReminderScheduler
import com.koki.widget.WidgetUpdater
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

private class RecordingNotifier : ReminderNotifier {
    val posted = mutableListOf<Pair<Long, Int>>()
    val cancelled = mutableListOf<Long>()
    var cancelAllCount = 0
    override suspend fun postReminder(task: Task, slot: Int, totalSlots: Int, gaming: Boolean): Boolean {
        posted.add(task.id to slot)
        return true
    }

    override fun cancelForTask(taskId: Long) {
        cancelled.add(taskId)
    }

    override fun cancelAll() {
        cancelAllCount++
    }
}

private class RecordingWidgetUpdater : WidgetUpdater {
    var updates = 0
    override suspend fun update() {
        updates++
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ReminderPipelineTest {

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var settings: SettingsRepository
    private lateinit var scheduler: ReminderScheduler
    private lateinit var notifier: RecordingNotifier
    private lateinit var widget: RecordingWidgetUpdater
    private lateinit var coordinator: TaskActionCoordinator
    private lateinit var shadowAlarm: ShadowAlarmManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        shadowAlarm = shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = TaskRepository(db.taskDao())
        settings = SettingsRepository(app)
        scheduler = ReminderScheduler(app, settings, repo)
        notifier = RecordingNotifier()
        widget = RecordingWidgetUpdater()
        coordinator = TaskActionCoordinator(repo, scheduler, notifier, widget, CompanionSignals(), settings)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun alarms() = shadowAlarm.scheduledAlarms
    private fun alarmTimes() = alarms().map { it.triggerAtTime }.sorted()

    @Test
    fun addTaskSchedulesConfiguredReminders() = runBlocking {
        val now = System.currentTimeMillis()
        val due = now + 30 * 60_000L
        val id = coordinator.addTask(Task(title = "Buy milk", dueAt = due, reminderMinutes = "10,0"))
        assertThat(alarms()).hasSize(2)
        assertThat(alarmTimes()).containsExactly(due - 10 * 60_000L, due).inOrder()
        assertThat(widget.updates).isEqualTo(1)
        assertThat(repo.get(id)?.title).isEqualTo("Buy milk")
        Unit
    }

    @Test
    fun completeCancelsEverythingAndBlocksDuplicateCompletion() = runBlocking {
        val now = System.currentTimeMillis()
        val due = now + 30 * 60_000L
        val id = coordinator.addTask(Task(title = "Pay rent", dueAt = due, reminderMinutes = "10,0"))
        assertThat(alarms()).hasSize(2)
        notifier.posted.add(id to 0)

        assertThat(coordinator.complete(id, now)).isTrue()

        val finished = repo.get(id)!!
        assertThat(finished.status).isEqualTo(STATUS_COMPLETED)
        assertThat(finished.completedAt).isEqualTo(now)
        assertThat(alarms()).isEmpty()
        assertThat(notifier.cancelled).contains(id)
        assertThat(repo.pending()).isEmpty()
        assertThat(repo.observeHistory().first()).hasSize(1)

        val updatesAfterFirst = widget.updates
        // Duplicate completion is rejected and changes nothing.
        assertThat(coordinator.complete(id, now + 1000)).isFalse()
        assertThat(repo.observeHistory().first()).hasSize(1)
        assertThat(widget.updates).isEqualTo(updatesAfterFirst)
        assertThat(alarms()).isEmpty()
        Unit
    }

    @Test
    fun snoozeReplacesOldPlanWithSingleReminder() = runBlocking {
        val now = System.currentTimeMillis()
        val due = now + 30 * 60_000L
        val id = coordinator.addTask(Task(title = "Call mum", dueAt = due, reminderMinutes = "10,0"))
        assertThat(alarms()).hasSize(2)
        notifier.cancelled.clear()

        assertThat(coordinator.snooze(id, 15, now)).isTrue()
        val snoozed = repo.get(id)!!
        val expected = now + 15 * 60_000L
        assertThat(snoozed.status).isEqualTo(STATUS_PENDING)
        assertThat(snoozed.dueAt).isEqualTo(expected)
        assertThat(snoozed.snoozedUntil).isEqualTo(expected)
        assertThat(alarms()).hasSize(1)
        assertThat(alarmTimes()).containsExactly(expected)
        assertThat(notifier.cancelled).contains(id)

        // Snoozing again cancels the replacement and schedules one new alarm.
        val now2 = now + 60_000L
        assertThat(coordinator.snooze(id, 5, now2)).isTrue()
        val expected2 = now2 + 5 * 60_000L
        assertThat(repo.get(id)!!.dueAt).isEqualTo(expected2)
        assertThat(alarms()).hasSize(1)
        assertThat(alarmTimes()).containsExactly(expected2)
        Unit
    }

    @Test
    fun recurringCompletionArchivesOccurrenceAndSchedulesNext() = runBlocking {
        val now = System.currentTimeMillis()
        val due = now + 60_000L
        val id = coordinator.addTask(Task(title = "Standup", dueAt = due, recurrence = RECURRENCE_DAILY, reminderMinutes = "0"))
        assertThat(coordinator.complete(id, now)).isTrue()

        val original = repo.get(id)!!
        assertThat(original.status).isEqualTo(STATUS_COMPLETED)
        val pending = repo.pending()
        assertThat(pending).hasSize(1)
        val next = pending.single()
        assertThat(next.id).isNotEqualTo(id)
        assertThat(next.title).isEqualTo("Standup")
        assertThat(next.recurrence).isEqualTo(RECURRENCE_DAILY)
        assertThat(next.dueAt).isEqualTo(due + 24 * 60 * 60 * 1000L)
        assertThat(alarms()).hasSize(1)
        assertThat(alarmTimes()).containsExactly(next.dueAt)
        Unit
    }

    @Test
    fun dismissHandlesOneOffAndRecurringTasks() = runBlocking {
        val now = System.currentTimeMillis()
        val oneOff = coordinator.addTask(Task(title = "One off", dueAt = now + 30 * 60_000L))
        assertThat(coordinator.dismiss(oneOff, now)).isTrue()
        assertThat(repo.get(oneOff)!!.status).isEqualTo(STATUS_DISMISSED)
        assertThat(alarms()).isEmpty()

        val recurring = coordinator.addTask(
            Task(title = "Daily", dueAt = now + 60_000L, recurrence = RECURRENCE_DAILY)
        )
        assertThat(coordinator.dismiss(recurring, now)).isTrue()
        val skipped = repo.get(recurring)!!
        assertThat(skipped.status).isEqualTo(STATUS_PENDING)
        assertThat(skipped.dueAt).isEqualTo(now + 60_000L + 24 * 60 * 60 * 1000L)
        assertThat(alarms()).hasSize(1)
        Unit
    }

    @Test
    fun updateReschedulesAndDeleteCancels() = runBlocking {
        val now = System.currentTimeMillis()
        val due = now + 30 * 60_000L
        val id = coordinator.addTask(Task(title = "Draft", dueAt = due))
        assertThat(alarms()).hasSize(1)

        val editedDue = now + 2 * 60 * 60_000L
        val task = repo.get(id)!!
        assertThat(coordinator.updateTask(task.copy(title = "Final draft", dueAt = editedDue, reminderMinutes = "15,0"))).isTrue()
        assertThat(repo.get(id)!!.title).isEqualTo("Final draft")
        assertThat(alarms()).hasSize(2)
        assertThat(alarmTimes()).containsExactly(editedDue - 15 * 60_000L, editedDue).inOrder()
        notifier.cancelled.clear()

        coordinator.delete(id)
        assertThat(repo.get(id)).isNull()
        assertThat(alarms()).isEmpty()
        assertThat(notifier.cancelled).contains(id)
        Unit
    }

    @Test
    fun gamingModeUsesConfiguredNotificationSequence() = runBlocking {
        settings.setGamingMode(true)
        val now = System.currentTimeMillis()
        val due = now + 30 * 60_000L
        coordinator.addTask(Task(title = "Boss fight", dueAt = due, reminderMinutes = "10,0"))
        assertThat(alarms()).hasSize(GAMING_SEQUENCE_MINUTES.size)
        assertThat(alarmTimes()).containsExactly(
            *GAMING_SEQUENCE_MINUTES.map { due + it * 60_000L }.toTypedArray()
        ).inOrder()

        settings.setGamingMode(false)
        scheduler.rescheduleAll()
        assertThat(alarms()).hasSize(2)
        assertThat(alarmTimes()).containsExactly(due - 10 * 60_000L, due).inOrder()
        Unit
    }

    @Test
    fun rescheduleAllRestoresOnlyPendingTasksAfterLoss() = runBlocking {
        val now = System.currentTimeMillis()
        val first = coordinator.addTask(Task(title = "A", dueAt = now + 30 * 60_000L))
        val second = coordinator.addTask(Task(title = "B", dueAt = now + 60 * 60_000L))
        assertThat(alarms()).hasSize(2)

        // Simulate a reboot: AlarmManager forgets everything.
        scheduler.cancel(first)
        scheduler.cancel(second)
        assertThat(alarms()).isEmpty()

        coordinator.complete(first, now)
        scheduler.rescheduleAll()
        assertThat(alarms()).hasSize(1)
        assertThat(alarmTimes()).containsExactly(now + 60 * 60_000L)
        Unit
    }
}
