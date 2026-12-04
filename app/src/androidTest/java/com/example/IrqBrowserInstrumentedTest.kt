package com.example

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device / Android 15 Instrumentation Tests verifying MainActivity launch,
 * GeckoView viewport mounting, navigation controls, and incoming YouTube intent handling.
 */
@RunWith(AndroidJUnit4::class)
class IrqBrowserInstrumentedTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun appContext_matchesApplicationId() {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
  }

  @Test
  fun mainScreen_rendersBrowserControlsAndViewport() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("address_bar_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("browser_viewport").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_home_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_library_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("library_bottom_sheet").assertIsDisplayed()
  }

  @Test
  fun incomingYouTubeViewIntent_triggersVideoDetectionFab() {
    val intent = Intent(
      ApplicationProvider.getApplicationContext(),
      MainActivity::class.java
    ).apply {
      action = Intent.ACTION_VIEW
      data = Uri.parse("https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=track")
    }

    ActivityScenario.launch<MainActivity>(intent).use {
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("video_detected_fab").assertIsDisplayed()
    }
  }
}
