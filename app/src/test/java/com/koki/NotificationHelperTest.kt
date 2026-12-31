package com.koki

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.koki.data.local.Task
import com.koki.data.prefs.SettingsRepository
import com.koki.service.NotificationHelper
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NotificationHelperTest {

    private lateinit var app: Application
    private lateinit var settings: SettingsRepository
    private lateinit var helper: NotificationHelper
    private lateinit var nm: NotificationManager
    private fun notifications(): List<Notification> = shadowOf(nm).allNotifications

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        settings = SettingsRepository(app)
        helper = NotificationHelper(app, settings)
        nm = app.getSystemService(NotificationManager::class.java)
        nm.cancelAll()
    }

    private fun task(due: Long = System.currentTimeMillis() + 15 * 60_000L + 59_000L) =
        Task(id = 42, title = "Buy milk", notes = "Semi skimmed", category = "Errand", dueAt = due, snoozeMinutes = 15)

    @Test
    fun reminderNotificationHasWorkingActions() = runBlocking {
        val posted = helper.postReminder(task(), slot = 0, totalSlots = 1, gaming = false)
        assertThat(posted).isTrue()
        val list = notifications()
        assertThat(list).hasSize(1)
        val n = list.single()
        assertThat(n.extras.getCharSequence(Notification.EXTRA_TITLE).toString()).isEqualTo("Buy milk")
        assertThat(n.extras.getCharSequence(Notification.EXTRA_TEXT).toString()).contains("Due in 15 min")
        val actionTitles = n.actions.map { it.title.toString() }
        assertThat(actionTitles).containsExactly("Done", "Snooze 15 min", "Dismiss").inOrder()
        assertThat(n.actions.all { it.actionIntent != null }).isTrue()
    }

    @Test
    fun repeatedRemindersReplaceInsteadOfStacking() = runBlocking {
        val t = task()
        helper.postReminder(t, slot = 0, totalSlots = 5, gaming = true)
        helper.postReminder(t, slot = 1, totalSlots = 5, gaming = true)
        helper.postReminder(t, slot = 2, totalSlots = 5, gaming = true)
        val list = notifications()
        assertThat(list).hasSize(1)
        val text = list.single().extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertThat(text).contains("Gaming alert 3 of 5")

        helper.cancelForTask(t.id)
        assertThat(notifications()).isEmpty()
    }

    @Test
    fun quietHoursSuppressNotification() = runBlocking {
        val now = ZonedDateTime.now()
        val minute = now.hour * 60 + now.minute
        settings.setQuietHoursEnabled(true)
        // Wide window around the current minute so a minute rollover during
        // the test cannot move the clock outside quiet hours.
        settings.setQuietStart((minute + 1435) % 1440)
        settings.setQuietEnd((minute + 25) % 1440)

        val posted = helper.postReminder(task(), slot = 0, totalSlots = 1, gaming = false)
        assertThat(posted).isFalse()
        assertThat(notifications()).isEmpty()

        settings.setQuietHoursEnabled(false)
        val postedLater = helper.postReminder(task(), slot = 0, totalSlots = 1, gaming = false)
        assertThat(postedLater).isTrue()
        assertThat(notifications()).hasSize(1)
    }

    @Test
    fun missingNotificationPermissionPostsNothing() = runBlocking {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val posted = helper.postReminder(task(), slot = 0, totalSlots = 1, gaming = false)
        assertThat(posted).isFalse()
        assertThat(notifications()).isEmpty()
    }

    @Test
    fun companionNotificationIsOngoingAndHasHideAction() {
        val n = helper.buildCompanionNotification()
        assertThat(n.flags and Notification.FLAG_ONGOING_EVENT).isNotEqualTo(0)
        assertThat(n.actions.map { it.title.toString() }).contains("Hide")
        assertThat(n.channelId).isEqualTo(NotificationHelper.CHANNEL_COMPANION)
    }

    @Test
    fun soundPreferenceSelectsDifferentChannel() = runBlocking {
        val t = task()
        helper.postReminder(t, slot = 0, totalSlots = 1, gaming = false)
        assertThat(notifications().single().channelId).isEqualTo(NotificationHelper.CHANNEL_ALERT)
        helper.cancelAll()
        settings.setReminderSound(false)
        helper.postReminder(t, slot = 0, totalSlots = 1, gaming = false)
        assertThat(notifications().single().channelId).isEqualTo(NotificationHelper.CHANNEL_SILENT)
    }
}
