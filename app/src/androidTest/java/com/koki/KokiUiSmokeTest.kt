package com.koki

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KokiUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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
