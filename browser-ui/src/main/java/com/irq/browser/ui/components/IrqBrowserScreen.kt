package com.irq.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.irq.browser.ui.IrqBrowserActions
import com.irq.browser.ui.IrqBrowserUiState
import com.irq.browser.ui.R
import com.irq.browser.ui.VideoMetadataSheetState

@Composable
fun IrqBrowserScreen(
  uiState: IrqBrowserUiState,
  actions: IrqBrowserActions,
  monoFontFamily: FontFamily = FontFamily.Monospace,
  browserViewport: @Composable (Modifier) -> Unit
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val browser = uiState.browserState

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      actions.onSnackbarConsumed()
    }
  }

  // Handle system back cleanly: close open sheets, exit fullscreen, or navigate back in browser history.
  BackHandler(
    enabled = uiState.metadataSheetState !is VideoMetadataSheetState.Hidden ||
      uiState.isLibrarySheetOpen ||
      uiState.isSettingsSheetOpen ||
      browser.isFullscreen ||
      browser.canGoBack
  ) {
    when {
      uiState.metadataSheetState !is VideoMetadataSheetState.Hidden -> actions.onDismissVideoSheet()
      uiState.isLibrarySheetOpen -> actions.onDismissLibrary()
      uiState.isSettingsSheetOpen -> actions.onDismissSettings()
      browser.isFullscreen -> actions.onExitFullscreen()
      browser.canGoBack -> actions.onBack()
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      if (!browser.isFullscreen) {
        SmartAddressBar(
          currentUrl = browser.currentUrl,
          pageTitle = browser.pageTitle,
          security = browser.security,
          isLoading = browser.isLoading,
          loadingProgress = browser.loadingProgress,
          isBookmarked = uiState.isCurrentUrlBookmarked,
          showQuickBar = uiState.preferences.showQuickBar,
          onSubmit = actions::onSubmitUrlOrSearch,
          onPasteAndGo = actions::onPasteAndGo,
          onQuickNavigate = actions::onQuickNavigate,
          onToggleBookmark = actions::onToggleBookmark,
          onOpenCustomTabs = { actions.onOpenInCustomTabs(browser.currentUrl) }
        )
      }
    },
    bottomBar = {
      if (!browser.isFullscreen) {
        BrowserNavigationBar(
          canGoBack = browser.canGoBack,
          canGoForward = browser.canGoForward,
          isLoading = browser.isLoading,
          bridgeQueueCount = uiState.bridgeQueue.size,
          onBack = actions::onBack,
          onForward = actions::onForward,
          onReloadOrStop = actions::onReloadOrStop,
          onHome = actions::onHome,
          onOpenLibrary = actions::onOpenLibrary,
          onOpenSettings = actions::onOpenSettings
        )
      }
    },
    floatingActionButton = {
      if (!browser.isFullscreen) {
        VideoDetectedFab(
          detectedVideo = browser.detectedVideo,
          selectedQuality = uiState.selectedQuality,
          onClick = actions::onOpenVideoSheet
        )
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        browserViewport(
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .testTag("browser_viewport")
        )
      }

      val showInitialBootOverlay = browser.lastError == null &&
        (!browser.isEngineReady || (browser.isLoading && browser.pageTitle.isBlank() && browser.loadingProgress < 35))

      AnimatedVisibility(
        visible = showInitialBootOverlay,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.Center)
      ) {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
          ),
          modifier = Modifier
            .widthIn(max = 360.dp)
            .padding(24.dp)
            .testTag("browser_boot_overlay")
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(36.dp),
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = stringResource(R.string.engine_initializing_title),
              style = MaterialTheme.typography.titleMedium,
              textAlign = TextAlign.Center
            )
            Text(
              text = stringResource(R.string.engine_initializing_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center
            )
            FilledTonalButton(
              onClick = { actions.onOpenInCustomTabs(browser.currentUrl) },
              modifier = Modifier.testTag("boot_open_custom_tabs_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.OpenInBrowser,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = stringResource(R.string.action_open_custom_tabs),
                modifier = Modifier.padding(start = 6.dp)
              )
            }
          }
        }
      }

      if (browser.isFullscreen) {
        FilledTonalButton(
          onClick = actions::onExitFullscreen,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(16.dp)
            .testTag("exit_fullscreen_button")
        ) {
          Text(stringResource(R.string.exit_fullscreen))
        }
      }

      browser.lastError?.let { error ->
        BrowserErrorCard(
          error = error,
          onRetry = actions::onReloadOrStop,
          onGoHome = actions::onHome,
          onOpenCustomTabs = { actions.onOpenInCustomTabs(browser.currentUrl) },
          onDismiss = actions::onDismissError,
          modifier = Modifier.align(Alignment.TopCenter)
        )
      }
    }
  }

  val detectedVideo = browser.detectedVideo
  if (detectedVideo != null && uiState.metadataSheetState !is VideoMetadataSheetState.Hidden) {
    VideoMetadataBottomSheet(
      videoInfo = detectedVideo,
      sheetState = uiState.metadataSheetState,
      selectedQuality = uiState.selectedQuality,
      monoFontFamily = monoFontFamily,
      onSelectQuality = actions::onSelectDownloadQuality,
      onDismiss = actions::onDismissVideoSheet,
      onRetry = actions::onRetryVideoMetadata,
      onCopyLink = actions::onCopyVideoLink,
      onShareLink = actions::onShareVideoLink,
      onSendToBridge = actions::onSendToDownloadBridge,
      onOpenCustomTabs = actions::onOpenInCustomTabs
    )
  }

  if (uiState.isLibrarySheetOpen) {
    LibraryBottomSheet(
      history = uiState.history,
      bookmarks = uiState.bookmarks,
      onDismiss = actions::onDismissLibrary,
      onSelectUrl = actions::onOpenUrlFromLibrary,
      onDeleteHistoryItem = actions::onDeleteHistoryItem,
      onClearHistory = actions::onClearHistory,
      onDeleteBookmark = actions::onDeleteBookmark
    )
  }

  if (uiState.isSettingsSheetOpen) {
    SettingsAndBridgeSheet(
      preferences = uiState.preferences,
      bridgeQueue = uiState.bridgeQueue,
      monoFontFamily = monoFontFamily,
      onDismiss = actions::onDismissSettings,
      onThemeModeSelected = actions::onThemeModeSelected,
      onLanguageSelected = actions::onLanguageSelected,
      onEntryModeSelected = actions::onEntryModeSelected,
      onDefaultQualitySelected = actions::onDefaultQualitySelected,
      onToggleQuickBar = actions::onToggleQuickBar,
      onLaunchOfficialSignIn = actions::onLaunchOfficialSignIn,
      onClearSessionData = actions::onClearSessionData,
      onResendQueueItem = actions::onResendQueueItem,
      onDeleteBridgeItem = actions::onDeleteBridgeQueueItem,
      onClearBridgeQueue = actions::onClearBridgeQueue
    )
  }

  uiState.pendingDirectDownload?.let { candidate ->
    DirectDownloadConfirmDialog(
      candidate = candidate,
      onConfirm = { actions.onConfirmDirectDownload(candidate) },
      onDismiss = actions::onDismissDirectDownload
    )
  }
}
