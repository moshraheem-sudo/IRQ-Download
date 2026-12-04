package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.irq.browser.core.BrowserError
import com.irq.browser.core.BrowserSecurityState
import com.irq.browser.core.BrowserState
import com.irq.browser.core.DirectDownloadCandidate
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.localstorage.AppLanguage
import com.irq.browser.localstorage.BridgeQueueEntity
import com.irq.browser.localstorage.ThemeMode
import com.irq.browser.localstorage.YouTubeEntryMode
import com.irq.browser.ui.IrqBrowserActions
import com.irq.browser.ui.IrqBrowserUiState
import com.irq.browser.ui.VideoMetadataSheetState
import com.irq.browser.ui.components.IrqBrowserScreen
import com.irq.browser.ui.theme.IrqBrowserTheme
import com.irq.browser.urldetector.YouTubeVideoUrlDetector
import com.irq.browser.videometadata.VideoMetadata
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private val detector = YouTubeVideoUrlDetector()

  @Test
  fun `app name matches IRQ Browser`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("IRQ Browser", appName)
  }

  @Test
  fun `video detected fab appears and opens metadata bottom sheet`() {
    val detected = detector.detect("https://m.youtube.com/watch?v=dQw4w9WgXcQ&si=track")!!
    val metadata = VideoMetadata(
      videoId = detected.videoId,
      title = "Official Demo Video",
      authorName = "IRQ Channel",
      authorUrl = "https://www.youtube.com/@IRQChannel",
      thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      canonicalUrl = detected.canonicalUrl,
      videoType = detected.type
    )

    var uiState by mutableStateOf(
      IrqBrowserUiState(
        browserState = BrowserState(
          currentUrl = detected.originalUrl,
          pageTitle = "Official Demo Video",
          security = BrowserSecurityState(isSecure = true, host = "m.youtube.com"),
          detectedVideo = detected,
          isEngineReady = true
        )
      )
    )

    val actions = FakeBrowserActions(
      onOpenSheet = {
        uiState = uiState.copy(metadataSheetState = VideoMetadataSheetState.Loaded(metadata))
      },
      onSelectQuality = { quality ->
        uiState = uiState.copy(selectedQuality = quality)
      }
    )

    composeTestRule.setContent {
      IrqBrowserTheme {
        IrqBrowserScreen(
          uiState = uiState,
          actions = actions,
          browserViewport = { modifier -> Box(modifier = modifier) }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("quick_youtube_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("paste_and_go_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_detected_fab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_detected_fab").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("video_metadata_bottom_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_metadata_title").assertTextEquals("Official Demo Video")
    composeTestRule.onNodeWithTag("quality_option_FHD_1080P").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("quality_option_AUDIO_ONLY").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("quality_option_FHD_1080P").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(DownloadQualityPreset.FHD_1080P, uiState.selectedQuality)
    composeTestRule.onNodeWithTag("send_to_bridge_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `security error card renders without ssl bypass action in RTL Arabic`() {
    val uiState = IrqBrowserUiState(
      browserState = BrowserState(
        currentUrl = "https://untrusted.example.com",
        lastError = BrowserError.SecurityError(
          url = "https://untrusted.example.com",
          reason = "Invalid certificate"
        )
      )
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        IrqBrowserTheme(themeMode = ThemeMode.DARK) {
          IrqBrowserScreen(
            uiState = uiState,
            actions = FakeBrowserActions(),
            browserViewport = { modifier -> Box(modifier = modifier) }
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("browser_error_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_home_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("video_detected_fab").assertDoesNotExist()
  }

  @Test
  fun `initial boot overlay displays while browser engine prepares YouTube`() {
    val uiState = IrqBrowserUiState(
      browserState = BrowserState(
        isEngineReady = false,
        isLoading = true,
        pageTitle = ""
      )
    )

    composeTestRule.setContent {
      IrqBrowserTheme {
        IrqBrowserScreen(
          uiState = uiState,
          actions = FakeBrowserActions(),
          browserViewport = { modifier -> Box(modifier = modifier) }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("browser_boot_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("boot_open_custom_tabs_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_home_button").assertIsDisplayed()
  }

  @Test
  fun `library and settings bridge sheets render all controls`() {
    var uiState by mutableStateOf(
      IrqBrowserUiState(
        browserState = BrowserState(isEngineReady = true),
        isLibrarySheetOpen = true
      )
    )

    composeTestRule.setContent {
      IrqBrowserTheme {
        IrqBrowserScreen(
          uiState = uiState,
          actions = FakeBrowserActions(),
          browserViewport = { modifier -> Box(modifier = modifier) }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("library_bottom_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("history_tab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bookmarks_tab").assertIsDisplayed()

    uiState = uiState.copy(isLibrarySheetOpen = false, isSettingsSheetOpen = true)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_bridge_sheet").assertIsDisplayed()
    composeTestRule.onNodeWithTag("official_signin_custom_tab_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bridge_queue_tab").performClick()
    composeTestRule.waitForIdle()
  }

  private class FakeBrowserActions(
    private val onOpenSheet: () -> Unit = {},
    private val onSelectQuality: (DownloadQualityPreset) -> Unit = {}
  ) : IrqBrowserActions {
    override fun onSubmitUrlOrSearch(input: String) = Unit
    override fun onPasteAndGo() = Unit
    override fun onQuickNavigate(url: String) = Unit
    override fun onBack() = Unit
    override fun onForward() = Unit
    override fun onReloadOrStop() = Unit
    override fun onHome() = Unit
    override fun onExitFullscreen() = Unit
    override fun onDismissError() = Unit
    override fun onToggleBookmark() = Unit
    override fun onOpenVideoSheet() = onOpenSheet()
    override fun onDismissVideoSheet() = Unit
    override fun onRetryVideoMetadata() = Unit
    override fun onSelectDownloadQuality(quality: DownloadQualityPreset) = onSelectQuality(quality)
    override fun onCopyVideoLink(url: String) = Unit
    override fun onShareVideoLink(url: String, title: String?) = Unit
    override fun onSendToDownloadBridge() = Unit
    override fun onOpenInCustomTabs(url: String) = Unit
    override fun onLaunchOfficialSignIn() = Unit
    override fun onOpenLibrary() = Unit
    override fun onDismissLibrary() = Unit
    override fun onDeleteHistoryItem(id: Long) = Unit
    override fun onClearHistory() = Unit
    override fun onDeleteBookmark(url: String) = Unit
    override fun onOpenUrlFromLibrary(url: String) = Unit
    override fun onOpenSettings() = Unit
    override fun onDismissSettings() = Unit
    override fun onThemeModeSelected(mode: ThemeMode) = Unit
    override fun onLanguageSelected(language: AppLanguage) = Unit
    override fun onEntryModeSelected(mode: YouTubeEntryMode) = Unit
    override fun onDefaultQualitySelected(quality: DownloadQualityPreset) = Unit
    override fun onToggleQuickBar(show: Boolean) = Unit
    override fun onClearSessionData() = Unit
    override fun onResendQueueItem(item: BridgeQueueEntity) = Unit
    override fun onDeleteBridgeQueueItem(id: Long) = Unit
    override fun onClearBridgeQueue() = Unit
    override fun onConfirmDirectDownload(candidate: DirectDownloadCandidate) = Unit
    override fun onDismissDirectDownload() = Unit
    override fun onSnackbarConsumed() = Unit
  }
}
