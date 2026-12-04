package com.example

import android.app.Application
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.irq.browser.authentication.CustomTabAuthLauncher
import com.irq.browser.authentication.CustomTabImportContract
import com.irq.browser.authentication.CustomTabLaunchResult
import com.irq.browser.core.BrowserEngine
import com.irq.browser.core.BrowserSessionManager
import com.irq.browser.core.DirectDownloadCandidate
import com.irq.browser.downloadbridge.BridgeExportPayload
import com.irq.browser.downloadbridge.BridgeSendResult
import com.irq.browser.downloadbridge.DirectDownloadDecision
import com.irq.browser.downloadbridge.DirectDownloadResult
import com.irq.browser.downloadbridge.DownloadBridge
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.localstorage.AppLanguage
import com.irq.browser.localstorage.BookmarkRepository
import com.irq.browser.localstorage.BridgeQueueEntity
import com.irq.browser.localstorage.BridgeQueueRepository
import com.irq.browser.localstorage.BrowserHistoryRepository
import com.irq.browser.localstorage.BrowserPreferencesRepository
import com.irq.browser.localstorage.BrowserUserPreferences
import com.irq.browser.localstorage.ThemeMode
import com.irq.browser.localstorage.YouTubeEntryMode
import com.irq.browser.ui.IrqBrowserActions
import com.irq.browser.ui.IrqBrowserUiState
import com.irq.browser.ui.VideoMetadataSheetState
import com.irq.browser.urldetector.VideoType
import com.irq.browser.urldetector.VideoUrlInfo
import com.irq.browser.videometadata.MetadataResolutionResult
import com.irq.browser.videometadata.VideoMetadata
import com.irq.browser.videometadata.VideoMetadataResolver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModel(
  application: Application,
  val browserEngine: BrowserEngine,
  private val sessionManager: BrowserSessionManager,
  private val metadataResolver: VideoMetadataResolver,
  private val downloadBridge: DownloadBridge,
  private val customTabAuthLauncher: CustomTabAuthLauncher,
  private val historyRepository: BrowserHistoryRepository,
  private val bookmarkRepository: BookmarkRepository,
  private val bridgeQueueRepository: BridgeQueueRepository,
  private val preferencesRepository: BrowserPreferencesRepository
) : AndroidViewModel(application), IrqBrowserActions {

  private val appContext = application.applicationContext

  private val metadataSheetState = MutableStateFlow<VideoMetadataSheetState>(VideoMetadataSheetState.Hidden)
  private val isLibraryOpen = MutableStateFlow(false)
  private val isSettingsOpen = MutableStateFlow(false)
  private val pendingDirectDownload = MutableStateFlow<DirectDownloadCandidate?>(null)
  private val snackbarMessage = MutableStateFlow<String?>(null)
  private val selectedQualityOverride = MutableStateFlow<DownloadQualityPreset?>(null)

  private var metadataJob: Job? = null
  private var lastLoadedVideoId: String? = null

  private val isCurrentBookmarked = browserEngine.state
    .map { it.currentUrl }
    .distinctUntilChanged()
    .flatMapLatest { url -> bookmarkRepository.observeIsBookmarked(url) }

  private val localUiFlags = combine(
    metadataSheetState,
    isLibraryOpen,
    isSettingsOpen,
    pendingDirectDownload,
    snackbarMessage,
    selectedQualityOverride
  ) { values ->
    LocalUiFlags(
      metadataSheetState = values[0] as VideoMetadataSheetState,
      isLibraryOpen = values[1] as Boolean,
      isSettingsOpen = values[2] as Boolean,
      pendingDirectDownload = values[3] as DirectDownloadCandidate?,
      snackbarMessage = values[4] as String?,
      selectedQualityOverride = values[5] as DownloadQualityPreset?
    )
  }

  val uiState: StateFlow<IrqBrowserUiState> = combine(
    browserEngine.state,
    preferencesRepository.preferences,
    isCurrentBookmarked,
    historyRepository.history,
    bookmarkRepository.bookmarks,
    bridgeQueueRepository.queue,
    localUiFlags
  ) { values ->
    val browserState = values[0] as com.irq.browser.core.BrowserState
    val preferences = values[1] as BrowserUserPreferences
    val bookmarked = values[2] as Boolean
    @Suppress("UNCHECKED_CAST")
    val history = values[3] as List<com.irq.browser.localstorage.HistoryEntryEntity>
    @Suppress("UNCHECKED_CAST")
    val bookmarks = values[4] as List<com.irq.browser.localstorage.BookmarkEntity>
    @Suppress("UNCHECKED_CAST")
    val bridgeQueue = values[5] as List<BridgeQueueEntity>
    val flags = values[6] as LocalUiFlags

    IrqBrowserUiState(
      browserState = browserState,
      preferences = preferences,
      isCurrentUrlBookmarked = bookmarked,
      history = history,
      bookmarks = bookmarks,
      bridgeQueue = bridgeQueue,
      selectedQuality = flags.selectedQualityOverride ?: preferences.defaultQuality,
      metadataSheetState = flags.metadataSheetState,
      isLibrarySheetOpen = flags.isLibraryOpen,
      isSettingsSheetOpen = flags.isSettingsOpen,
      pendingDirectDownload = flags.pendingDirectDownload,
      snackbarMessage = flags.snackbarMessage
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = IrqBrowserUiState()
  )

  init {
    customTabAuthLauncher.bindAndWarmup()
    browserEngine.initialize(appContext)

    viewModelScope.launch {
      browserEngine.visitedPages.collect { event ->
        val detected = browserEngine.state.value.detectedVideo
        val videoId = if (detected?.originalUrl == event.url || detected?.canonicalUrl == event.url) {
          detected.videoId
        } else {
          null
        }
        historyRepository.recordVisit(
          url = event.url,
          title = event.title,
          videoId = videoId
        )
      }
    }

    viewModelScope.launch {
      browserEngine.directDownloads.collect { candidate ->
        when (val decision = downloadBridge.canDirectDownload(
          url = candidate.url,
          mimeType = candidate.mimeType,
          suggestedFileName = candidate.suggestedFileName
        )) {
          is DirectDownloadDecision.Allowed -> {
            pendingDirectDownload.value = candidate
          }
          is DirectDownloadDecision.Blocked -> {
            snackbarMessage.value = decision.reason
          }
        }
      }
    }

    viewModelScope.launch {
      browserEngine.state
        .map { it.detectedVideo }
        .distinctUntilChanged()
        .collect { detected ->
          if (detected == null) {
            lastLoadedVideoId = null
            if (metadataSheetState.value !is VideoMetadataSheetState.Hidden) {
              metadataSheetState.value = VideoMetadataSheetState.Hidden
            }
          } else if (detected.videoId != lastLoadedVideoId &&
            metadataSheetState.value !is VideoMetadataSheetState.Hidden
          ) {
            fetchMetadataForVideo(detected)
          }
        }
    }
  }

  fun handleIncomingIntent(intent: Intent?, showImportFeedback: Boolean = false) {
    val url = CustomTabImportContract.extractUrlFromIntent(intent) ?: return
    browserEngine.loadUrl(url)
    if (showImportFeedback) {
      snackbarMessage.value = appContext.getString(R.string.msg_imported_from_custom_tab)
    }
  }

  override fun onSubmitUrlOrSearch(input: String) {
    browserEngine.searchYouTube(input)
  }

  override fun onPasteAndGo() {
    val clipboard = ContextCompat.getSystemService(appContext, ClipboardManager::class.java)
    val clipText = clipboard?.primaryClip
      ?.takeIf { it.itemCount > 0 }
      ?.getItemAt(0)
      ?.coerceToText(appContext)
      ?.toString()
      ?.trim()

    if (clipText.isNullOrBlank()) {
      snackbarMessage.value = appContext.getString(R.string.msg_clipboard_empty)
    } else {
      browserEngine.searchYouTube(clipText)
    }
  }

  override fun onQuickNavigate(url: String) {
    browserEngine.loadUrl(url)
  }

  override fun onBack() {
    browserEngine.goBack()
  }

  override fun onForward() {
    browserEngine.goForward()
  }

  override fun onReloadOrStop() {
    if (browserEngine.state.value.isLoading) {
      browserEngine.stopLoading()
    } else {
      browserEngine.reload()
    }
  }

  override fun onHome() {
    val entryUrl = uiState.value.preferences.entryMode.homeUrl
    browserEngine.goHome(entryUrl)
  }

  override fun onExitFullscreen() {
    browserEngine.exitFullscreen()
  }

  override fun onDismissError() {
    browserEngine.clearError()
  }

  override fun onToggleBookmark() {
    val current = browserEngine.state.value
    val url = current.currentUrl
    viewModelScope.launch {
      if (uiState.value.isCurrentUrlBookmarked) {
        bookmarkRepository.removeBookmark(url)
      } else {
        val loadedMetadata = (metadataSheetState.value as? VideoMetadataSheetState.Loaded)?.metadata
        bookmarkRepository.saveBookmark(
          url = url,
          title = current.pageTitle.ifBlank { loadedMetadata?.title ?: url },
          videoId = current.detectedVideo?.videoId,
          thumbnailUrl = loadedMetadata?.thumbnailUrl
        )
      }
    }
  }

  override fun onOpenVideoSheet() {
    val video = browserEngine.state.value.detectedVideo ?: return
    if (metadataSheetState.value is VideoMetadataSheetState.Loaded && lastLoadedVideoId == video.videoId) {
      return
    }
    fetchMetadataForVideo(video)
  }

  override fun onDismissVideoSheet() {
    metadataJob?.cancel()
    metadataSheetState.value = VideoMetadataSheetState.Hidden
  }

  override fun onRetryVideoMetadata() {
    val video = browserEngine.state.value.detectedVideo ?: return
    lastLoadedVideoId = null
    fetchMetadataForVideo(video)
  }

  private fun fetchMetadataForVideo(video: VideoUrlInfo) {
    metadataJob?.cancel()
    metadataSheetState.value = VideoMetadataSheetState.Loading
    metadataJob = viewModelScope.launch {
      when (val result = metadataResolver.resolve(video)) {
        is MetadataResolutionResult.Success -> {
          lastLoadedVideoId = video.videoId
          metadataSheetState.value = VideoMetadataSheetState.Loaded(result.metadata)
        }
        is MetadataResolutionResult.Unavailable -> {
          metadataSheetState.value = VideoMetadataSheetState.Unavailable(result.reason)
        }
        is MetadataResolutionResult.NetworkError -> {
          metadataSheetState.value = VideoMetadataSheetState.Unavailable(result.message)
        }
      }
    }
  }

  override fun onSelectDownloadQuality(quality: DownloadQualityPreset) {
    selectedQualityOverride.value = quality
  }

  override fun onCopyVideoLink(url: String) {
    val clipboard = ContextCompat.getSystemService(appContext, ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("YouTube Link", url))
    snackbarMessage.value = appContext.getString(R.string.msg_link_copied)
  }

  override fun onShareVideoLink(url: String, title: String?) {
    val text = if (!title.isNullOrBlank()) "$title\n$url" else url
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
      putExtra(Intent.EXTRA_SUBJECT, title ?: "YouTube")
    }
    val chooser = Intent.createChooser(
      shareIntent,
      appContext.getString(R.string.msg_share_chooser_title)
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    appContext.startActivity(chooser)
  }

  override fun onSendToDownloadBridge() {
    val currentState = browserEngine.state.value
    val video = currentState.detectedVideo ?: return
    val loadedMetadata: VideoMetadata? = (metadataSheetState.value as? VideoMetadataSheetState.Loaded)?.metadata
    val effectiveMetadata = loadedMetadata ?: currentState.pageTitle
      .takeIf { it.isNotBlank() }
      ?.let { title ->
        VideoMetadata(
          videoId = video.videoId,
          title = title,
          authorName = "YouTube",
          authorUrl = null,
          thumbnailUrl = "https://i.ytimg.com/vi/${video.videoId}/hqdefault.jpg",
          canonicalUrl = video.canonicalUrl,
          videoType = video.type
        )
      }
    val chosenQuality = uiState.value.selectedQuality
    val payload = downloadBridge.buildSanitizedPayload(
      videoInfo = video,
      metadata = effectiveMetadata,
      preferredQuality = chosenQuality
    )

    viewModelScope.launch {
      when (val result = downloadBridge.sendToBridge(appContext, payload)) {
        is BridgeSendResult.SentToIrqDownload -> {
          bridgeQueueRepository.recordPayload(payload, status = "SENT")
          snackbarMessage.value = appContext.getString(R.string.msg_bridge_sent)
        }
        is BridgeSendResult.QueuedForFutureIntegration -> {
          bridgeQueueRepository.recordPayload(payload, status = "QUEUED")
          snackbarMessage.value = appContext.getString(R.string.msg_bridge_queued)
        }
        is BridgeSendResult.ValidationFailed -> {
          snackbarMessage.value = result.reason
        }
      }
    }
  }

  override fun onOpenInCustomTabs(url: String) {
    launchCustomTabsInternal(url = url, signInMode = false)
  }

  override fun onLaunchOfficialSignIn() {
    launchCustomTabsInternal(
      url = CustomTabAuthLauncher.OFFICIAL_GOOGLE_YOUTUBE_SIGNIN_URL,
      signInMode = true
    )
  }

  private fun launchCustomTabsInternal(url: String, signInMode: Boolean) {
    val importIntent = Intent(appContext, CustomTabImportReceiver::class.java).apply {
      action = CustomTabImportContract.ACTION_IMPORT_FROM_CUSTOM_TAB
    }
    val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    } else {
      PendingIntent.FLAG_UPDATE_CURRENT
    }
    val importPendingIntent = PendingIntent.getBroadcast(
      appContext,
      1001,
      importIntent,
      pendingFlags
    )

    val toolbarColor = android.graphics.Color.parseColor("#0F1623")
    val secondaryColor = android.graphics.Color.parseColor("#1E293B")
    val importLabel = appContext.getString(com.irq.browser.ui.R.string.import_from_custom_tab)

    val result = if (signInMode) {
      customTabAuthLauncher.launchOfficialSignIn(
        launcherContext = appContext.let { ctx ->
          // Note: CustomTabsIntent with FLAG_ACTIVITY_NEW_TASK safely launches from appContext if needed,
          // and Activity context can also be used. Setting NEW_TASK via launcher ensures clean launch.
          ctx
        },
        toolbarColor = toolbarColor,
        secondaryColor = secondaryColor,
        importActionLabel = importLabel,
        importPendingIntent = importPendingIntent
      )
    } else {
      customTabAuthLauncher.launchUrl(
        launcherContext = appContext,
        url = url,
        toolbarColor = toolbarColor,
        secondaryColor = secondaryColor,
        importActionLabel = importLabel,
        importPendingIntent = importPendingIntent
      )
    }

    if (result is CustomTabLaunchResult.Failed) {
      snackbarMessage.value = result.reason
    } else if (result is CustomTabLaunchResult.FallbackUsed) {
      snackbarMessage.value = result.reason
    }
  }

  override fun onOpenLibrary() {
    isLibraryOpen.value = true
  }

  override fun onDismissLibrary() {
    isLibraryOpen.value = false
  }

  override fun onDeleteHistoryItem(id: Long) {
    viewModelScope.launch { historyRepository.deleteEntry(id) }
  }

  override fun onClearHistory() {
    viewModelScope.launch { historyRepository.clearAll() }
  }

  override fun onDeleteBookmark(url: String) {
    viewModelScope.launch { bookmarkRepository.removeBookmark(url) }
  }

  override fun onOpenUrlFromLibrary(url: String) {
    isLibraryOpen.value = false
    browserEngine.loadUrl(url)
  }

  override fun onOpenSettings() {
    isSettingsOpen.value = true
  }

  override fun onDismissSettings() {
    isSettingsOpen.value = false
  }

  override fun onThemeModeSelected(mode: ThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }

  override fun onLanguageSelected(language: AppLanguage) {
    viewModelScope.launch {
      preferencesRepository.setLanguage(language)
      val targetLocales = when (language) {
        AppLanguage.SYSTEM -> androidx.core.os.LocaleListCompat.getEmptyLocaleList()
        AppLanguage.ARABIC -> androidx.core.os.LocaleListCompat.forLanguageTags("ar")
        AppLanguage.ENGLISH -> androidx.core.os.LocaleListCompat.forLanguageTags("en")
      }
      val currentLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
      if (currentLocales.toLanguageTags() != targetLocales.toLanguageTags()) {
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(targetLocales)
      }
    }
  }

  override fun onEntryModeSelected(mode: YouTubeEntryMode) {
    viewModelScope.launch {
      preferencesRepository.setEntryMode(mode)
      browserEngine.goHome(mode.homeUrl)
    }
  }

  override fun onDefaultQualitySelected(quality: DownloadQualityPreset) {
    selectedQualityOverride.value = null
    viewModelScope.launch {
      preferencesRepository.setDefaultQuality(quality)
    }
  }

  override fun onToggleQuickBar(show: Boolean) {
    viewModelScope.launch {
      preferencesRepository.setShowQuickBar(show)
    }
  }

  override fun onClearSessionData() {
    sessionManager.resetSession(clearSiteData = true)
    browserEngine.initialize(appContext)
    snackbarMessage.value = appContext.getString(R.string.msg_session_cleared)
  }

  override fun onResendQueueItem(item: BridgeQueueEntity) {
    val videoType = runCatching { VideoType.valueOf(item.videoType) }.getOrDefault(VideoType.WATCH)
    val quality = runCatching { DownloadQualityPreset.valueOf(item.preferredQuality) }
      .getOrDefault(DownloadQualityPreset.HD_720P)
    val payload = BridgeExportPayload(
      videoId = item.videoId,
      canonicalUrl = item.canonicalUrl,
      shareUrl = item.shareUrl,
      videoType = videoType,
      title = item.title,
      authorName = item.authorName,
      thumbnailUrl = item.thumbnailUrl,
      preferredQuality = quality
    )
    viewModelScope.launch {
      when (val result = downloadBridge.sendToBridge(appContext, payload)) {
        is BridgeSendResult.SentToIrqDownload -> {
          snackbarMessage.value = appContext.getString(R.string.msg_bridge_sent)
        }
        is BridgeSendResult.QueuedForFutureIntegration -> {
          snackbarMessage.value = appContext.getString(R.string.msg_bridge_queued)
        }
        is BridgeSendResult.ValidationFailed -> {
          snackbarMessage.value = result.reason
        }
      }
    }
  }

  override fun onDeleteBridgeQueueItem(id: Long) {
    viewModelScope.launch { bridgeQueueRepository.deleteItem(id) }
  }

  override fun onClearBridgeQueue() {
    viewModelScope.launch { bridgeQueueRepository.clearAll() }
  }

  override fun onConfirmDirectDownload(candidate: DirectDownloadCandidate) {
    pendingDirectDownload.value = null
    viewModelScope.launch {
      when (val result = downloadBridge.enqueueDirectDownload(
        context = appContext,
        url = candidate.url,
        suggestedFileName = candidate.suggestedFileName,
        mimeType = candidate.mimeType
      )) {
        is DirectDownloadResult.Started -> {
          snackbarMessage.value = appContext.getString(R.string.msg_direct_download_started, result.fileName)
        }
        is DirectDownloadResult.BlockedByPolicy -> {
          snackbarMessage.value = result.reason
        }
        is DirectDownloadResult.Failed -> {
          snackbarMessage.value = result.reason
        }
      }
    }
  }

  override fun onDismissDirectDownload() {
    pendingDirectDownload.value = null
  }

  override fun onSnackbarConsumed() {
    snackbarMessage.value = null
  }

  override fun onCleared() {
    customTabAuthLauncher.unbind()
    browserEngine.release()
    super.onCleared()
  }

  private data class LocalUiFlags(
    val metadataSheetState: VideoMetadataSheetState,
    val isLibraryOpen: Boolean,
    val isSettingsOpen: Boolean,
    val pendingDirectDownload: DirectDownloadCandidate?,
    val snackbarMessage: String?,
    val selectedQualityOverride: DownloadQualityPreset?
  )

  class Factory(
    private val application: Application,
    private val container: IrqBrowserContainer
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return BrowserViewModel(
        application = application,
        browserEngine = container.browserEngine,
        sessionManager = container.sessionManager,
        metadataResolver = container.videoMetadataResolver,
        downloadBridge = container.downloadBridge,
        customTabAuthLauncher = container.customTabAuthLauncher,
        historyRepository = container.historyRepository,
        bookmarkRepository = container.bookmarkRepository,
        bridgeQueueRepository = container.bridgeQueueRepository,
        preferencesRepository = container.preferencesRepository
      ) as T
    }
  }
}
