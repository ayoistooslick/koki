package com.koki

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.koki.data.repository.TaskRepository
import com.koki.di.ReceiverEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KokiUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var repo: TaskRepository

    @Before
    fun clearTasks() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val entry = EntryPointAccessors.fromApplication(context, ReceiverEntryPoint::class.java)
        repo = entry.taskRepository()
        runBlocking { repo.deleteAll() }
    }

    @Test
    fun onboardingCanBeSkippedAndATaskCanBeCreatedEditedAndDeleted() {
        composeRule.waitUntil(15_000) {
            hasTag("onboarding_skip") || hasTag("add_task")
        }
        if (hasTag("onboarding_skip")) {
            composeRule.onNodeWithTag("onboarding_skip").performClick()
        }
        composeRule.waitUntil(15_000) { hasTag("add_task") }

        // Create
        composeRule.onNodeWithTag("add_task").performClick()
        composeRule.waitUntil(8_000) { hasTag("editor_title") }
        composeRule.onNodeWithTag("editor_title").performTextInput("Instrumented task")
        composeRule.waitUntil(5_000) { hasTag("editor_save") }
        composeRule.onNodeWithTag("editor_save").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Instrumented task").fetchSemanticsNodes().isNotEmpty()
        }

        // Open details and edit
        composeRule.onAllNodesWithText("Instrumented task").onLast().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Delete task").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Edit").performScrollTo().performClick()
        composeRule.waitUntil(8_000) { hasTag("editor_title") }
        composeRule.onNodeWithTag("editor_title").performTextClearance()
        composeRule.onNodeWithTag("editor_title").performTextInput("Edited task")
        composeRule.onNodeWithTag("editor_save").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Edited task").fetchSemanticsNodes().isNotEmpty()
        }

        // Delete with confirmation
        composeRule.onAllNodesWithText("Edited task").onLast().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Delete task").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Delete task").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Delete this task?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Edited task").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun hasTag(tag: String): Boolean =
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
}
