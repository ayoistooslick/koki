package com.koki

import android.app.ActivityManager
import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KokiUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()


    @Test
    fun floatingCompanionCanBeTappedAndDraggedWithoutKillingTheApp() {
        val activity = composeRule.activity
        val manager = activity.getSystemService(android.content.Context.ACTIVITY_SERVICE) as ActivityManager

        composeRule.waitUntil(10_000) {
            manager.getRunningServices(100).any {
                it.service.className.endsWith("FloatingCompanionService")
            }
        }

        val metrics = activity.resources.displayMetrics
        val density = metrics.density
        val x = metrics.widthPixels - (52f * density)
        val y = metrics.heightPixels * 0.42f

        injectTap(x, y)
        SystemClock.sleep(350)

        val downTime = SystemClock.uptimeMillis()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val move = MotionEvent.obtain(downTime, downTime + 120, MotionEvent.ACTION_MOVE, x - 64f * density, y + 72f * density, 0)
        val up = MotionEvent.obtain(downTime, downTime + 220, MotionEvent.ACTION_UP, x - 64f * density, y + 72f * density, 0)
        try {
            instrumentation.uiAutomation.injectInputEvent(down, true)
            instrumentation.uiAutomation.injectInputEvent(move, true)
            instrumentation.uiAutomation.injectInputEvent(up, true)
        } finally {
            down.recycle()
            move.recycle()
            up.recycle()
        }

        SystemClock.sleep(500)
        assertTrue("Main activity unexpectedly finished after companion gesture", !composeRule.activity.isFinishing)
        assertTrue(
            "Floating companion service stopped after tap/drag",
            manager.getRunningServices(100).any {
                it.service.className.endsWith("FloatingCompanionService")
            }
        )
    }

    private fun injectTap(x: Float, y: Float) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(downTime, downTime + 80, MotionEvent.ACTION_UP, x, y, 0)
        try {
            instrumentation.uiAutomation.injectInputEvent(down, true)
            instrumentation.uiAutomation.injectInputEvent(up, true)
        } finally {
            down.recycle()
            up.recycle()
        }
    }

    @Test
    fun onboardingCanBeSkippedAndATaskCanBeCreated() {
        composeRule.waitUntil(10_000) {
            hasTag("onboarding_skip") || hasTag("add_task")
        }
        if (hasTag("onboarding_skip")) {
            composeRule.onNodeWithTag("onboarding_skip").performClick()
        }
        composeRule.waitUntil(10_000) { hasTag("add_task") }

        composeRule.onNodeWithTag("add_task").performClick()
        composeRule.waitUntil(5_000) { hasTag("editor_title") }
        composeRule.onNodeWithTag("editor_title").performTextInput("Instrumented task")
        composeRule.waitUntil(3_000) { hasTag("editor_save") }
        composeRule.onNodeWithTag("editor_save").performClick()

        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Instrumented task").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun hasTag(tag: String): Boolean =
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
}
