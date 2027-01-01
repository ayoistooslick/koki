package com.koki

import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.koki.character.KokiCharacterState
import com.koki.data.local.STATUS_PENDING
import com.koki.data.local.Task
import com.koki.di.ReceiverEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that the shared character state follows real task data and that a
 * due task produces a real system notification with actions.
 */
@RunWith(AndroidJUnit4::class)
class KokiDueStateInstrumentedTest {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext
    private lateinit var entry: ReceiverEntryPoint

    @Before
    fun setUp() {
        entry = EntryPointAccessors.fromApplication(context, ReceiverEntryPoint::class.java)
        val ui = androidx.test.uiautomator.UiDevice.getInstance(instrumentation)
        ui.executeShellCommand("appops set com.koki SCHEDULE_EXACT_ALARM allow")
        ui.executeShellCommand("pm grant com.koki android.permission.POST_NOTIFICATIONS")
        runBlocking {
            entry.taskRepository().deleteAll()
            entry.notifier().cancelAll()
        }
    }

    private fun waitFor(timeoutMs: Long, check: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (check()) return true
            Thread.sleep(150)
        }
        return check()
    }

    @Test
    fun sharedStateTurnsAngryForOverdueTaskAndHappyAfterCompletion() {
        val repo = entry.taskRepository()
        val coordinator = entry.coordinator()
        val controller = entry.kokiStateController()
        val overdue = Task(
            title = "Overdue task",
            dueAt = System.currentTimeMillis() - 60_000L,
            reminderMinutes = ""
        )
        val id = runBlocking { repo.add(overdue) }
        assertThat(waitFor(8_000) { controller.state.value == KokiCharacterState.ANGRY }).isTrue()

        runBlocking { coordinator.complete(id) }
        assertThat(waitFor(8_000) { controller.state.value == KokiCharacterState.HAPPY }).isTrue()
    }

    @Test
    fun dueTaskPostsRealNotificationWithActions() {
        val repo = entry.taskRepository()
        val scheduler = entry.scheduler()
        val notifier = entry.notifier()
        val task = Task(
            title = "Notification task",
            dueAt = System.currentTimeMillis() + 2_000L,
            reminderMinutes = "0",
            status = STATUS_PENDING
        )
        val id = runBlocking { repo.add(task) }
        val stored = runBlocking { repo.get(id) }!!
        runBlocking { scheduler.schedule(stored) }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val found = waitFor(20_000) {
            manager.activeNotifications.any { it.notification.extras.getString("android.title") == "Notification task" }
        }
        assertThat(found).isTrue()
        val posted = manager.activeNotifications.first { it.notification.extras.getString("android.title") == "Notification task" }
        assertThat(posted.notification.actions.size).isAtLeast(2)
        val actionTitles = posted.notification.actions.mapNotNull { it.title?.toString() }
        assertThat(actionTitles).contains("Done")
        assertThat(actionTitles.any { it.contains("Snooze", ignoreCase = true) }).isTrue()

        // Completing the task clears the notification and restores the shared state.
        runBlocking { entry.coordinator().complete(id) }
        assertThat(waitFor(8_000) {
            manager.activeNotifications.none { it.notification.extras.getString("android.title") == "Notification task" }
        }).isTrue()
        assertThat(waitFor(8_000) { entry.kokiStateController().state.value == KokiCharacterState.HAPPY }).isTrue()
        notifier.cancelAll()
    }
}
