package com.irq.browser.downloadbridge

import com.irq.browser.urldetector.VideoType

/**
 * Download quality & format presets forwarded cleanly to IRQ Download (or queued locally).
 * Preserves full compliance: carries only user-selected quality preference, never cookies/streams.
 */
enum class DownloadQualityPreset(
  val shortLabel: String,
  val containerLabel: String,
  val resolutionHeight: Int?,
  val isAudioOnly: Boolean
) {
  BEST_AVAILABLE(
    shortLabel = "Auto Best",
    containerLabel = "MP4",
    resolutionHeight = 2160,
    isAudioOnly = false
  ),
  FHD_1080P(
    shortLabel = "1080p",
    containerLabel = "MP4",
    resolutionHeight = 1080,
    isAudioOnly = false
  ),
  HD_720P(
    shortLabel = "720p",
    containerLabel = "MP4",
    resolutionHeight = 720,
    isAudioOnly = false
  ),
  SD_480P(
    shortLabel = "480p",
    containerLabel = "MP4",
    resolutionHeight = 480,
    isAudioOnly = false
  ),
  DATA_SAVER_360P(
    shortLabel = "360p",
    containerLabel = "MP4",
    resolutionHeight = 360,
    isAudioOnly = false
  ),
  AUDIO_ONLY(
    shortLabel = "Audio",
    containerLabel = "M4A",
    resolutionHeight = null,
    isAudioOnly = true
  )
}

/**
 * Sanitized public payload prepared for future integration with IRQ Download.
 *
 * Security rule: contains strictly public video metadata and canonical URLs.
 * Cookies, authorization tokens, and user session headers are NEVER included.
 */
data class BridgeExportPayload(
  val videoId: String,
  val canonicalUrl: String,
  val shareUrl: String,
  val videoType: VideoType,
  val title: String?,
  val authorName: String?,
  val thumbnailUrl: String?,
  val preferredQuality: DownloadQualityPreset = DownloadQualityPreset.HD_720P,
  val createdAtEpochMs: Long = System.currentTimeMillis()
)

sealed class BridgeSendResult {
  data class SentToIrqDownload(val payload: BridgeExportPayload) : BridgeSendResult()
  data class QueuedForFutureIntegration(
    val payload: BridgeExportPayload,
    val reason: String
  ) : BridgeSendResult()

  data class ValidationFailed(val reason: String) : BridgeSendResult()
}

sealed class DirectDownloadDecision {
  data class Allowed(val normalizedUrl: String, val safeFileName: String) : DirectDownloadDecision()
  data class Blocked(val reason: String) : DirectDownloadDecision()
}

sealed class DirectDownloadResult {
  data class Started(val downloadId: Long, val fileName: String) : DirectDownloadResult()
  data class BlockedByPolicy(val reason: String) : DirectDownloadResult()
  data class Failed(val reason: String) : DirectDownloadResult()
}
