package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityLaunchRobolectricTest {

  @get:Rule
  val activityRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `main activity launches cleanly and renders full browser chrome and sheets`() {
    activityRule.waitForIdle()

    activityRule.onNodeWithTag("address_bar_input").assertIsDisplayed()
    activityRule.onNodeWithTag("paste_and_go_button").assertIsDisplayed()
    activityRule.onNodeWithTag("bookmark_toggle_button").assertIsDisplayed()
    activityRule.onNodeWithTag("open_custom_tabs_button").assertIsDisplayed()
    activityRule.onNodeWithTag("quick_youtube_bar").assertIsDisplayed()
    activityRule.onNodeWithTag("nav_back_button").assertIsDisplayed()
    activityRule.onNodeWithTag("nav_forward_button").assertIsDisplayed()
    activityRule.onNodeWithTag("nav_reload_button").assertIsDisplayed()
    activityRule.onNodeWithTag("nav_home_button").assertIsDisplayed()
    activityRule.onNodeWithTag("nav_library_button").assertIsDisplayed()
    activityRule.onNodeWithTag("nav_settings_button").assertIsDisplayed()

    // Open Library bottom sheet directly on the launched MainActivity
    activityRule.onNodeWithTag("nav_library_button").performClick()
    activityRule.waitForIdle()
    activityRule.onNodeWithTag("library_bottom_sheet").assertIsDisplayed()
  }
}
