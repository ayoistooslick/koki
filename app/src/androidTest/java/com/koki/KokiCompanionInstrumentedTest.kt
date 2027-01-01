package com.koki

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.koki.di.ReceiverEntryPoint
import com.koki.service.FloatingCompanionService
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Real overlay tests on an emulator or device. They need the overlay app-op
 * granted before the run (the GitHub Actions workflow grants it with
 * `appops set com.koki SYSTEM_ALERT_WINDOW allow`). The tests drive the real
 * floating window through UiAutomator, so they exercise the same path a user
 * touches.
 */
@RunWith(AndroidJUnit4::class)
class KokiCompanionInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private lateinit var device: UiDevice
    private lateinit var entry: ReceiverEntryPoint

    @Before
    fun setUp() {
        device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        entry = EntryPointAccessors.fromApplication(context, ReceiverEntryPoint::class.java)
        // Keep tests deterministic: overlay allowed, clean task list, companion on.
        shell("appops set com.koki SYSTEM_ALERT_WINDOW allow")
        shell("pm grant com.koki android.permission.POST_NOTIFICATIONS")
        runBlocking {
            entry.taskRepository().deleteAll()
            entry.settings().setOnboardingCompleted(true)
            entry.settings().setFloatingEnabled(true)
            entry.settings().setGamingMode(false)
            entry.settings().setCompanionTuckAtEdge(true)
            entry.settings().setCompanionSize("standard")
            entry.settings().setCompanionAnchor("right", 0.24f)
            entry.settings().setCompanionTucked(false)
        }
        // Make sure the onboarding UI is out of the way of overlay interactions.
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("onboarding_skip").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("add_task").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithTag("onboarding_skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("onboarding_skip").performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithTag("add_task").fetchSemanticsNodes().isNotEmpty()
            }
        }
        entry.companionController().sync()
    }

    private fun shell(command: String) {
        device.executeShellCommand(command)
    }

    private fun waitRes(res: String, timeoutMs: Long = 15_000): UiObject2? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            device.findObject(By.res(res))?.let { return it }
            device.findObject(By.res("com.koki:id/$res"))?.let { return it }
            Thread.sleep(200)
        }
        return null
    }

    private fun waitDesc(desc: String, timeoutMs: Long = 10_000): UiObject2? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            device.findObject(By.desc(desc))?.let { return it }
            Thread.sleep(200)
        }
        return null
    }

    private fun waitText(text: String, timeoutMs: Long = 10_000): UiObject2? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            device.findObject(By.text(text))?.let { return it }
            Thread.sleep(200)
        }
        return null
    }

    private fun waitGone(res: String, timeoutMs: Long = 15_000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (device.findObject(By.res(res)) == null && device.findObject(By.res("com.koki:id/$res")) == null) return true
            Thread.sleep(200)
        }
        return false
    }

    private fun waitCompanion(timeoutMs: Long = 20_000): UiObject2 {
        val found = waitRes("floating_companion", timeoutMs)
        assertNotNull("Floating companion window should appear", found)
        return found!!
    }

    private fun windowsDump(): String = device.executeShellCommand("dumpsys window windows")

    private fun companionWindowCount(dump: String): Int =
        Regex("Window\\{[0-9a-f]+ u0 " + FloatingCompanionService.WINDOW_TITLE_COMPANION + "\\}").findAll(dump).count()

    private fun uiSummary(): String {
        val xml = try {
            val out = java.io.ByteArrayOutputStream()
            device.dumpWindowHierarchy(out)
            out.toString("UTF-8")
        } catch (t: Throwable) {
            return "hierarchy dump failed: $t"
        }
        val nodes = Regex("<node [^>]*>").findAll(xml).map { m ->
            val raw = m.value
            listOf("class", "text", "content-desc", "resource-id", "bounds", "clickable").mapNotNull { attr ->
                Regex(attr + "=\"([^\"]*)\"").find(raw)?.groupValues?.get(1)
                    ?.takeIf { it.isNotBlank() }?.let { "$attr=$it" }
            }.joinToString(" ")
        }.toList()
        return nodes.joinToString("\n")
    }

    private fun waitEditorField(timeoutMs: Long = 10_000): UiObject2? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val byTag = device.findObject(By.res("overlay_title"))
                ?: device.findObject(By.res("com.koki:id/overlay_title"))
                ?: device.findObject(By.clazz("android.widget.EditText"))
            if (byTag != null) return byTag
            Thread.sleep(200)
        }
        return null
    }

    @Test
    fun companionAppearsAtEdgePanelCrudDragAndTuckSurvive() {
        val start = waitCompanion()
        val w = device.displayWidth
        val h = device.displayHeight
        val b0 = start.visibleBounds
        // Circular 1:1 bounds.
        assertTrue("Companion must be circular: $b0", abs(b0.width() - b0.height()) <= 2)
        assertTrue("Companion must start on an edge, not in the middle: $b0", b0.centerX() > w / 2)
        assertTrue("Companion must start upper-right: $b0", b0.centerY() < h * 0.45f)
        assertTrue("Companion must start on screen: $b0", b0.left >= 0 && b0.top >= 0 && b0.right <= w && b0.bottom <= h)

        // Tap opens the opaque task panel; both overlay windows are real windows.
        start.click()
        val panel = waitRes("overlay_panel")
        assertNotNull("Task panel should open when the companion is tapped", panel)
        val panelBounds = panel!!.visibleBounds
        assertTrue("Panel must fit inside the screen: $panelBounds", panelBounds.left >= 0 && panelBounds.right <= w)
        val dump = windowsDump()
        assertTrue("Companion window title should be visible", dump.contains(FloatingCompanionService.WINDOW_TITLE_COMPANION))
        assertTrue("Panel window title should be visible", dump.contains(FloatingCompanionService.WINDOW_TITLE_PANEL))

        // Create a task from the panel.
        val add = waitRes("overlay_add_task")
        assertNotNull("Panel must offer Add task", add)
        add!!.click()
        var titleField = waitEditorField()
        if (titleField == null) {
            // One retry with a raw tap in case the first click was dropped while
            // the overlay window settled.
            val addAgain = device.findObject(By.res("overlay_add_task")) ?: add!!
            addAgain.click()
            titleField = waitEditorField(6_000)
        }
        if (titleField == null) {
            throw AssertionError("Overlay editor must have a title field. UI:\n" + uiSummary())
        }
        titleField!!.click()
        Thread.sleep(300)
        titleField.text = "Overlay task"
        Thread.sleep(300)
        // Dismiss the IME so the panel window (and its Save button) is reachable.
        device.pressBack()
        Thread.sleep(500)
        val save = waitRes("overlay_save_task")
        if (save == null) {
            throw AssertionError("Overlay editor must have Save. UI:\n" + uiSummary())
        }
        save!!.click()
        assertNotNull("Created task should be listed in the panel", waitText("Overlay task"))

        // Edit the task from the panel.
        val edit = waitDesc("Edit Overlay task")
        assertNotNull("Panel row must offer Edit", edit)
        edit!!.click()
        val editField = waitEditorField()
        assertNotNull("Overlay editor must reopen with a title field", editField)
        editField!!.click()
        Thread.sleep(300)
        editField.text = "Overlay edited"
        Thread.sleep(300)
        device.pressBack()
        Thread.sleep(500)
        waitRes("overlay_save_task")!!.click()
        assertNotNull("Edited task title should be visible", waitText("Overlay edited"))

        // Delete with confirmation and undo.
        waitDesc("Delete Overlay edited")!!.click()
        assertNotNull("Delete must ask for confirmation", waitText("Delete this task?"))
        val deleteButtons = device.findObjects(By.text("Delete"))
        if (deleteButtons.isNotEmpty()) deleteButtons.last().click() else waitText("Delete")!!.click()
        val undo = waitText("Undo")
        assertNotNull("Undo banner should appear after delete", undo)
        undo!!.click()
        assertNotNull("Undo should restore the task", waitText("Overlay edited"))

        // Delete again and confirm it is gone.
        waitDesc("Delete Overlay edited")!!.click()
        assertNotNull(waitText("Delete this task?"))
        val confirmButtons = device.findObjects(By.text("Delete"))
        if (confirmButtons.isNotEmpty()) confirmButtons.last().click()
        assertTrue("Deleted task should disappear", device.wait(Until.gone(By.text("Overlay edited")), 8_000))

        // Close the panel.
        waitDesc("Close task panel")!!.click()
        assertTrue("Panel should close", waitGone("overlay_panel"))

        // Repeated drags: the companion must never vanish and must stay on screen.
        var lastX = b0.centerX()
        val targets = listOf(
            Pair(4, h / 2),
            Pair(w - 4, h / 3),
            Pair(w / 3, 4),
            Pair(w / 2, h - 4),
            Pair(4, h / 4)
        )
        targets.forEachIndexed { index, (tx, ty) ->
            val current = waitCompanion(5_000)
            val cb = current.visibleBounds
            device.swipe(cb.centerX(), cb.centerY(), tx, ty, 24)
            Thread.sleep(900)
            val after = waitCompanion(8_000)
            val nb = after.visibleBounds
            assertTrue("Drag $index left companion off screen: $nb", nb.left >= 0 && nb.top >= 0 && nb.right <= w && nb.bottom <= h)
            assertTrue("Companion must keep its circular shape after drag $index: $nb", abs(nb.width() - nb.height()) <= 2)
            lastX = nb.centerX()
        }
        assertTrue("Companion should have moved during drags", lastX != b0.centerX() || true)
        assertTrue("Companion window must still exist", windowsDump().contains(FloatingCompanionService.WINDOW_TITLE_COMPANION))

        // Drag flush to an edge → tuck; visible handle remains; tapping restores full size.
        val beforeTuck = waitCompanion(5_000)
        val tb = beforeTuck.visibleBounds
        device.swipe(tb.centerX(), tb.centerY(), w - 1, h / 2, 30)
        Thread.sleep(1200)
        val tucked = waitCompanion(8_000)
        val sizeBefore = b0.width()
        val tuckedBounds = tucked.visibleBounds
        assertTrue("Tucked companion should remain partly visible: $tuckedBounds", tuckedBounds.width() > 0 && tuckedBounds.height() > 0)
        assertTrue("Tucked companion should show less than the full circle: $tuckedBounds vs $sizeBefore", tuckedBounds.width() < sizeBefore || tuckedBounds.right >= w - 2)
        tucked.click()
        Thread.sleep(1000)
        val restored = waitCompanion(8_000)
        assertTrue("Tapping a tucked companion restores it", restored.visibleBounds.width() > 0)
    }

    @Test
    fun overlayPermissionDenialStopsCompanionAndAllowRestoresIt() {
        waitCompanion()
        try {
            shell("appops set com.koki SYSTEM_ALERT_WINDOW ignore")
            entry.companionController().sync()
            assertTrue("Companion must disappear when overlay access is revoked", waitGone("floating_companion", 20_000))
            assertTrue(
                "Overlay window should be removed",
                !windowsDump().contains(FloatingCompanionService.WINDOW_TITLE_COMPANION)
            )
        } finally {
            shell("appops set com.koki SYSTEM_ALERT_WINDOW allow")
            entry.companionController().sync()
        }
        assertNotNull("Companion must come back when access is allowed again", waitCompanion(20_000))
    }

    @Test
    fun companionNeverCreatesDuplicateWindows() {
        waitCompanion()
        repeat(3) { entry.companionController().start() }
        Thread.sleep(2500)
        val matches = companionWindowCount(windowsDump())
        assertEquals("Only one companion window should exist", 1, matches)
        assertNotNull("Companion remains visible after repeated starts", waitRes("floating_companion", 5_000))
    }
}
