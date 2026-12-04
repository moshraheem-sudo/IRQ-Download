package com.irq.browser.core

import android.content.Context
import android.net.Uri
import android.os.Build
import android.view.View
import com.irq.browser.urldetector.VideoUrlDetector
import com.irq.browser.urldetector.YouTubeVideoUrlDetector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse
import java.net.URLEncoder

/**
 * Real [BrowserEngine] implementation powered by Mozilla GeckoView.
 *
 * Handles YouTube SPA dynamic navigation (`onLocationChange`), video URL detection via
 * [VideoUrlDetector], strict TLS security reporting, fullscreen playback callbacks, and
 * direct file download handoffs via [GeckoSession.ContentDelegate.onExternalResponse].
 */
class GeckoBrowserEngine(
  private val sessionManager: GeckoBrowserSessionManager,
  private val videoUrlDetector: VideoUrlDetector = YouTubeVideoUrlDetector()
) : BrowserEngine {

  override val engineName: String = "GeckoView"

  private val _state = MutableStateFlow(BrowserState())
  override val state: StateFlow<BrowserState> = _state.asStateFlow()

  private val _directDownloads = MutableSharedFlow<DirectDownloadCandidate>(extraBufferCapacity = 8)
  override val directDownloads: SharedFlow<DirectDownloadCandidate> = _directDownloads.asSharedFlow()

  private val _visitedPages = MutableSharedFlow<VisitedPageEvent>(extraBufferCapacity = 16)
  override val visitedPages: SharedFlow<VisitedPageEvent> = _visitedPages.asSharedFlow()

  private var activeGeckoView: GeckoView? = null
  private var activeSession: GeckoSession? = null

  override fun checkCompatibility(context: Context): EngineCompatibilityResult {
    val supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
    if (supportedAbis.isEmpty()) {
      return EngineCompatibilityResult.Incompatible(
        engineName = engineName,
        reason = "Device ABI list is unavailable."
      )
    }

    val compatibleAbis = setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
    val hasCompatibleAbi = supportedAbis.any { it in compatibleAbis }
    return if (hasCompatibleAbi) {
      EngineCompatibilityResult.Compatible(engineName = engineName, supportedAbis = supportedAbis)
    } else {
      EngineCompatibilityResult.Incompatible(
        engineName = engineName,
        reason = "Unsupported CPU architecture: ${supportedAbis.joinToString()}"
      )
    }
  }

  override fun initialize(context: Context) {
    val compatibility = checkCompatibility(context)
    if (compatibility is EngineCompatibilityResult.Incompatible) {
      _state.update {
        it.copy(
          isEngineReady = false,
          lastError = BrowserError.EngineUnavailable(compatibility.reason)
        )
      }
      return
    }

    try {
      val session = sessionManager.getOrCreateGeckoSession()
      attachDelegates(session)
      activeSession = session
      activeGeckoView?.let { view ->
        if (view.session !== session) {
          view.releaseSession()
          view.setSession(session)
        }
      }
      _state.update { it.copy(isEngineReady = true, lastError = null) }

      val initialUrl = sessionManager.getLastRestorableUrl()
        ?.takeIf { it.isNotBlank() }
        ?: _state.value.currentUrl
      loadUrl(initialUrl)
    } catch (t: Throwable) {
      _state.update {
        it.copy(
          isEngineReady = false,
          lastError = BrowserError.EngineUnavailable(
            reason = t.message ?: "Failed to initialize GeckoView runtime.",
            cause = t
          )
        )
      }
    }
  }

  override fun createPlatformView(context: Context): View {
    return try {
      val view = GeckoView(context).apply {
        layoutParams = android.view.ViewGroup.LayoutParams(
          android.view.ViewGroup.LayoutParams.MATCH_PARENT,
          android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
      }
      activeGeckoView = view
      val session = activeSession ?: sessionManager.getOrCreateGeckoSession().also {
        attachDelegates(it)
        activeSession = it
        _state.update { state -> state.copy(isEngineReady = true, lastError = null) }
      }
      view.setSession(session)
      view
    } catch (t: Throwable) {
      activeGeckoView = null
      _state.update {
        it.copy(
          isEngineReady = false,
          lastError = BrowserError.EngineUnavailable(
            reason = t.message ?: "Unable to initialize GeckoView surface on this device.",
            cause = t
          )
        )
      }
      android.widget.FrameLayout(context).apply {
        layoutParams = android.view.ViewGroup.LayoutParams(
          android.view.ViewGroup.LayoutParams.MATCH_PARENT,
          android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
      }
    }
  }

  override fun detachPlatformView() {
    activeGeckoView?.releaseSession()
    activeGeckoView = null
  }

  override fun loadUrl(url: String) {
    val normalized = sanitizeInputToUrl(url)
    val session = activeSession
    if (session == null) {
      _state.update {
        it.copy(
          currentUrl = normalized,
          lastError = BrowserError.EngineUnavailable("Browser session is not initialized.")
        )
      }
      return
    }

    _state.update {
      it.copy(
        currentUrl = normalized,
        isLoading = true,
        lastError = null,
        detectedVideo = videoUrlDetector.detect(normalized)
      )
    }
    session.loadUri(normalized)
  }

  override fun searchYouTube(query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return

    // Extract embedded YouTube or web URLs from pasted share text (e.g., "Title https://youtu.be/...")
    val embeddedUrl = extractEmbeddedWebOrDeepLink(trimmed)
    if (embeddedUrl != null) {
      loadUrl(embeddedUrl)
      return
    }

    if (trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true) ||
      videoUrlDetector.isSupportedYouTubeUrl(trimmed) ||
      videoUrlDetector.detect(trimmed) != null ||
      looksLikeDomain(trimmed)
    ) {
      loadUrl(trimmed)
      return
    }

    val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
    loadUrl("https://m.youtube.com/results?search_query=$encoded")
  }

  override fun goBack(): Boolean {
    val session = activeSession ?: return false
    if (!_state.value.canGoBack) return false
    session.goBack()
    return true
  }

  override fun goForward(): Boolean {
    val session = activeSession ?: return false
    if (!_state.value.canGoForward) return false
    session.goForward()
    return true
  }

  override fun reload() {
    val session = activeSession
    if (session == null) {
      _state.update {
        it.copy(lastError = BrowserError.EngineUnavailable("Browser session is not initialized."))
      }
      return
    }
    _state.update { it.copy(lastError = null, isLoading = true) }
    session.reload()
  }

  override fun stopLoading() {
    activeSession?.stop()
    _state.update { it.copy(isLoading = false) }
  }

  override fun goHome(homeUrl: String) {
    loadUrl(homeUrl)
  }

  override fun exitFullscreen() {
    activeSession?.exitFullScreen()
    _state.update { it.copy(isFullscreen = false) }
  }

  override fun clearError() {
    _state.update { it.copy(lastError = null) }
  }

  override fun release() {
    detachPlatformView()
    sessionManager.closeSessionOnly()
    activeSession = null
  }

  private fun attachDelegates(session: GeckoSession) {
    session.navigationDelegate = object : GeckoSession.NavigationDelegate {
      override fun onLocationChange(
        session: GeckoSession,
        url: String?,
        perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
        hasUserGesture: Boolean
      ) {
        val current = url ?: return
        val detected = videoUrlDetector.detect(current)
        sessionManager.saveSnapshotUrl(current)
        _state.update {
          it.copy(
            currentUrl = current,
            detectedVideo = detected,
            lastError = null
          )
        }
      }

      override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
        _state.update { it.copy(canGoBack = canGoBack) }
      }

      override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
        _state.update { it.copy(canGoForward = canGoForward) }
      }

      override fun onLoadRequest(
        session: GeckoSession,
        request: GeckoSession.NavigationDelegate.LoadRequest
      ): GeckoResult<AllowOrDeny>? {
        val uri = request.uri
        val parsedScheme = runCatching { Uri.parse(uri).scheme?.lowercase() }.getOrNull()
        if (parsedScheme in setOf("intent", "vnd.youtube", "youtube")) {
          val detected = videoUrlDetector.detect(uri)
          if (detected != null) {
            loadUrl(detected.canonicalUrl)
          }
          return GeckoResult.fromValue(AllowOrDeny.DENY)
        }
        // Reject unsafe non-web schemes while allowing standard web pages and YouTube SPA links.
        val isAllowedScheme = parsedScheme in setOf("http", "https", "about", "blob", "data")
        return GeckoResult.fromValue(if (isAllowedScheme) AllowOrDeny.ALLOW else AllowOrDeny.DENY)
      }

      override fun onNewSession(
        session: GeckoSession,
        uri: String
      ): GeckoResult<GeckoSession>? {
        val detected = videoUrlDetector.detect(uri)
        val targetUrl = detected?.canonicalUrl ?: uri
        val scheme = runCatching { Uri.parse(targetUrl).scheme?.lowercase() }.getOrNull()
        if (scheme == "http" || scheme == "https") {
          loadUrl(targetUrl)
        }
        return GeckoResult.fromValue(null)
      }

      override fun onLoadError(
        session: GeckoSession,
        uri: String?,
        error: WebRequestError
      ): GeckoResult<String>? {
        val failingUrl = uri ?: _state.value.currentUrl
        val browserError = if (error.category == WebRequestError.ERROR_CATEGORY_SECURITY) {
          BrowserError.SecurityError(
            url = failingUrl,
            reason = "TLS/SSL certificate verification failed (code ${error.code})."
          )
        } else {
          BrowserError.NetworkError(
            url = failingUrl,
            errorCode = error.code,
            message = "Unable to load page safely (error ${error.code})."
          )
        }
        _state.update {
          it.copy(
            isLoading = false,
            lastError = browserError
          )
        }
        return null
      }
    }

    session.progressDelegate = object : GeckoSession.ProgressDelegate {
      override fun onPageStart(session: GeckoSession, url: String) {
        val detected = videoUrlDetector.detect(url)
        _state.update {
          it.copy(
            currentUrl = url,
            isLoading = true,
            loadingProgress = 5,
            detectedVideo = detected ?: it.detectedVideo,
            lastError = null
          )
        }
      }

      override fun onPageStop(session: GeckoSession, success: Boolean) {
        val snapshot = _state.value
        val syncedDetection = videoUrlDetector.detect(snapshot.currentUrl) ?: snapshot.detectedVideo
        _state.update {
          it.copy(
            isLoading = false,
            loadingProgress = 100,
            detectedVideo = syncedDetection
          )
        }
        if (success && snapshot.currentUrl.startsWith("http")) {
          _visitedPages.tryEmit(
            VisitedPageEvent(
              url = snapshot.currentUrl,
              title = snapshot.pageTitle.ifBlank { snapshot.currentUrl }
            )
          )
        }
      }

      override fun onProgressChange(session: GeckoSession, progress: Int) {
        _state.update { it.copy(loadingProgress = progress.coerceIn(0, 100)) }
      }

      override fun onSecurityChange(
        session: GeckoSession,
        securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
      ) {
        _state.update {
          it.copy(
            security = BrowserSecurityState(
              isSecure = securityInfo.isSecure,
              host = securityInfo.host,
              origin = securityInfo.origin
            )
          )
        }
      }
    }

    session.contentDelegate = object : GeckoSession.ContentDelegate {
      override fun onTitleChange(session: GeckoSession, title: String?) {
        val cleanTitle = title?.trim().orEmpty()
        _state.update { it.copy(pageTitle = cleanTitle) }
        val url = _state.value.currentUrl
        if (cleanTitle.isNotEmpty() && url.startsWith("http")) {
          _visitedPages.tryEmit(VisitedPageEvent(url = url, title = cleanTitle))
        }
      }

      override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
        _state.update { it.copy(isFullscreen = fullScreen) }
      }

      override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
        val headersLower = response.headers.entries.associate { (k, v) -> k.lowercase() to v }
        val mimeType = headersLower["content-type"]?.substringBefore(';')?.trim()
        val contentLength = headersLower["content-length"]?.trim()?.toLongOrNull()
        val contentDisposition = headersLower["content-disposition"]
        val suggestedName = extractFileName(response.uri, contentDisposition)

        _directDownloads.tryEmit(
          DirectDownloadCandidate(
            url = response.uri,
            suggestedFileName = suggestedName,
            mimeType = mimeType,
            contentLengthBytes = contentLength
          )
        )
      }
    }
  }

  internal fun sanitizeInputToUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return BrowserState.DEFAULT_YOUTUBE_HOME_URL
    videoUrlDetector.detect(trimmed)?.let { detected ->
      if (trimmed.startsWith("vnd.youtube:", ignoreCase = true) ||
        trimmed.startsWith("youtube:", ignoreCase = true) ||
        trimmed.startsWith("intent://", ignoreCase = true)
      ) {
        return detected.canonicalUrl
      }
    }
    return when {
      trimmed.startsWith("https://", ignoreCase = true) -> trimmed
      trimmed.startsWith("http://", ignoreCase = true) -> trimmed
      else -> "https://$trimmed"
    }
  }

  internal fun extractEmbeddedWebOrDeepLink(raw: String): String? {
    val webMatch = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE).find(raw)?.value
    if (webMatch != null) return webMatch
    val deepMatch = Regex("""(?:vnd\.youtube|youtube):[^\s]+""", RegexOption.IGNORE_CASE).find(raw)?.value
    if (deepMatch != null) return videoUrlDetector.detect(deepMatch)?.canonicalUrl
    return null
  }

  private fun looksLikeDomain(input: String): Boolean =
    !input.contains(' ') && input.contains('.') && input.length >= 4

  private fun extractFileName(url: String, contentDisposition: String?): String? {
    if (!contentDisposition.isNullOrBlank()) {
      val regex = Regex("""filename="?([^";]+)"?""", RegexOption.IGNORE_CASE)
      val match = regex.find(contentDisposition)
      if (match != null) return match.groupValues[1].trim()
    }
    return runCatching { Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() } }.getOrNull()
  }
}
