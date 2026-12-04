package com.irq.browser.ui

import com.irq.browser.core.BrowserState
import com.irq.browser.core.DirectDownloadCandidate
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.localstorage.AppLanguage
import com.irq.browser.localstorage.BookmarkEntity
import com.irq.browser.localstorage.BridgeQueueEntity
import com.irq.browser.localstorage.BrowserUserPreferences
import com.irq.browser.localstorage.HistoryEntryEntity
import com.irq.browser.localstorage.ThemeMode
import com.irq.browser.localstorage.YouTubeEntryMode
import com.irq.browser.videometadata.VideoMetadata

sealed class VideoMetadataSheetState {
  data object Hidden : VideoMetadataSheetState()
  data object Loading : VideoMetadataSheetState()
  data class Loaded(val metadata: VideoMetadata) : VideoMetadataSheetState()
  data class Unavailable(val reason: String) : VideoMetadataSheetState()
}

data class IrqBrowserUiState(
  val browserState: BrowserState = BrowserState(),
  val preferences: BrowserUserPreferences = BrowserUserPreferences(),
  val isCurrentUrlBookmarked: Boolean = false,
  val history: List<HistoryEntryEntity> = emptyList(),
  val bookmarks: List<BookmarkEntity> = emptyList(),
  val bridgeQueue: List<BridgeQueueEntity> = emptyList(),
  val selectedQuality: DownloadQualityPreset = DownloadQualityPreset.HD_720P,
  val metadataSheetState: VideoMetadataSheetState = VideoMetadataSheetState.Hidden,
  val isLibrarySheetOpen: Boolean = false,
  val isSettingsSheetOpen: Boolean = false,
  val pendingDirectDownload: DirectDownloadCandidate? = null,
  val snackbarMessage: String? = null
)

interface IrqBrowserActions {
  fun onSubmitUrlOrSearch(input: String)
  fun onPasteAndGo()
  fun onQuickNavigate(url: String)
  fun onBack()
  fun onForward()
  fun onReloadOrStop()
  fun onHome()
  fun onExitFullscreen()
  fun onDismissError()
  fun onToggleBookmark()
  fun onOpenVideoSheet()
  fun onDismissVideoSheet()
  fun onRetryVideoMetadata()
  fun onSelectDownloadQuality(quality: DownloadQualityPreset)
  fun onCopyVideoLink(url: String)
  fun onShareVideoLink(url: String, title: String?)
  fun onSendToDownloadBridge()
  fun onOpenInCustomTabs(url: String)
  fun onLaunchOfficialSignIn()
  fun onOpenLibrary()
  fun onDismissLibrary()
  fun onDeleteHistoryItem(id: Long)
  fun onClearHistory()
  fun onDeleteBookmark(url: String)
  fun onOpenUrlFromLibrary(url: String)
  fun onOpenSettings()
  fun onDismissSettings()
  fun onThemeModeSelected(mode: ThemeMode)
  fun onLanguageSelected(language: AppLanguage)
  fun onEntryModeSelected(mode: YouTubeEntryMode)
  fun onDefaultQualitySelected(quality: DownloadQualityPreset)
  fun onToggleQuickBar(show: Boolean)
  fun onClearSessionData()
  fun onResendQueueItem(item: BridgeQueueEntity)
  fun onDeleteBridgeQueueItem(id: Long)
  fun onClearBridgeQueue()
  fun onConfirmDirectDownload(candidate: DirectDownloadCandidate)
  fun onDismissDirectDownload()
  fun onSnackbarConsumed()
}
