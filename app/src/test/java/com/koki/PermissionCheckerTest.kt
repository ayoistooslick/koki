package com.koki

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.Application
import android.content.Context
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.koki.util.PermissionChecker
import com.koki.util.PermissionRepository
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PermissionCheckerTest {

    private lateinit var app: Application
    private lateinit var alarmManager: AlarmManager
    private lateinit var appOps: AppOpsManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        appOps = app.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowSettings.setCanDrawOverlays(false)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        shadowOf(appOps).setMode(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            app.packageName,
            AppOpsManager.MODE_IGNORED
        )
    }

    @Test
    fun allPermissionsOffByDefault() {
        val status = PermissionChecker.status(app)
        assertThat(status.notifications).isFalse()
        assertThat(status.overlay).isFalse()
        assertThat(status.exactAlarms).isFalse()
        assertThat(status.usageAccess).isFalse()
        assertThat(status.coreComplete).isFalse()
    }

    @Test
    fun grantedPermissionsAreReportedAccurately() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowSettings.setCanDrawOverlays(true)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(appOps).setMode(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            app.packageName,
            AppOpsManager.MODE_ALLOWED
        )
        val status = PermissionChecker.status(app)
        assertThat(status.notifications).isTrue()
        assertThat(status.overlay).isTrue()
        assertThat(status.exactAlarms).isTrue()
        assertThat(status.usageAccess).isTrue()
        assertThat(status.coreComplete).isTrue()
    }

    @Test
    fun repositoryRefreshesAfterRevocation() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowSettings.setCanDrawOverlays(true)
        val repo = PermissionRepository(app)
        assertThat(repo.status.value.notifications).isTrue()
        assertThat(repo.status.value.overlay).isTrue()

        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowSettings.setCanDrawOverlays(false)
        repo.refresh()
        assertThat(repo.status.value.notifications).isFalse()
        assertThat(repo.status.value.overlay).isFalse()
    }

    @Test
    fun partialPermissionsDoNotCountAsCoreComplete() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowSettings.setCanDrawOverlays(true)
        // Exact alarms remain off.
        val status = PermissionChecker.status(app)
        assertThat(status.notifications).isTrue()
        assertThat(status.overlay).isTrue()
        assertThat(status.exactAlarms).isFalse()
        assertThat(status.coreComplete).isFalse()
    }
}
