package com.repwise.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks a brand-new user through onboarding to the Today screen and checks the bottom navigation.
 * Uses the real app graph (fresh install state is guaranteed by `pm clear` in CI; see README).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class UiNavigationTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    @Before fun init() = hilt.inject()

    @Test fun onboardingToTodayAndTabs() {
        compose.onNodeWithText("Get started").performClick()
        compose.onNodeWithText("Continue").assertIsNotEnabled()
        compose.onNodeWithText("Age").performTextInput("29")
        compose.onNodeWithText("Height").performTextInput("176")
        compose.onNodeWithText("Current weight").performTextInput("74")
        compose.onNodeWithText("Continue").assertIsEnabled().performClick()
        repeat(4) { compose.onNodeWithText("Continue").performClick() } // goals, schedule, equipment, experience
        compose.onNodeWithText("Build my plan").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Start training").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Why this plan").assertIsDisplayed()
        compose.onNodeWithText("Start training").performClick()

        compose.waitUntil(5_000) { compose.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty() }
        listOf("Train", "Nutrition", "Progress", "Profile").forEach { tab ->
            compose.onAllNodesWithText(tab).onFirst().performClick()
            compose.waitForIdle()
        }
        compose.onAllNodesWithText("Today").onFirst().performClick()
        compose.onAllNodesWithText("Full Body A").onFirst().assertIsDisplayed()
    }

    @Test fun invalidAgeShowsError() {
        compose.onNodeWithText("Get started").performClick()
        compose.onNodeWithText("Age").performTextInput("12")
        compose.onNodeWithText("Enter an age between 16 and 90").assertIsDisplayed()
    }
}
