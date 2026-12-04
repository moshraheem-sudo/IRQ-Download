package com.irq.browser.downloadbridge

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import com.irq.browser.urldetector.VideoUrlInfo
import com.irq.browser.videometadata.VideoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI

/**
 * Default [DownloadBridge] implementation:
 * - Builds strictly cookieless, token-free [BridgeExportPayload] instances.
 * - Forwards payloads to IRQ Download via an explicit Intent contract when installed,
 *   or records them for local queue handoff when standalone.
 * - Uses Android [DownloadManager] only for permitted, non-DRM direct file downloads.
 */
class DefaultDownloadBridge : DownloadBridge {

  override fun buildSanitizedPayload(
    videoInfo: VideoUrlInfo,
    metadata: VideoMetadata?,
    preferredQuality: DownloadQualityPreset
  ): BridgeExportPayload {
    return BridgeExportPayload(
      videoId = videoInfo.videoId,
      canonicalUrl = videoInfo.canonicalUrl,
      shareUrl = videoInfo.shareUrl,
      videoType = videoInfo.type,
      title = metadata?.title?.takeIf { it.isNotBlank() },
      authorName = metadata?.authorName?.takeIf { it.isNotBlank() },
      thumbnailUrl = metadata?.thumbnailUrl?.takeIf { it.startsWith("https://") },
      preferredQuality = preferredQuality
    )
  }

  override suspend fun sendToBridge(
    context: Context,
    payload: BridgeExportPayload
  ): BridgeSendResult {
    if (payload.videoId.isBlank() || !payload.canonicalUrl.startsWith("https://")) {
      return BridgeSendResult.ValidationFailed("Invalid or non-HTTPS canonical video URL.")
    }

    val bridgeIntent = Intent(ACTION_IRQ_DOWNLOAD_IMPORT).apply {
      putExtra(EXTRA_VIDEO_ID, payload.videoId)
      putExtra(EXTRA_CANONICAL_URL, payload.canonicalUrl)
      putExtra(EXTRA_SHARE_URL, payload.shareUrl)
      putExtra(EXTRA_VIDEO_TYPE, payload.videoType.name)
      putExtra(EXTRA_TITLE, payload.title)
      putExtra(EXTRA_AUTHOR_NAME, payload.authorName)
      putExtra(EXTRA_THUMBNAIL_URL, payload.thumbnailUrl)
      putExtra(EXTRA_PREFERRED_QUALITY, payload.preferredQuality.name)
      putExtra(EXTRA_PREFERRED_CONTAINER, payload.preferredQuality.containerLabel)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val pm = context.packageManager
    val resolved = pm.resolveActivity(bridgeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    return if (resolved != null) {
      try {
        context.startActivity(bridgeIntent)
        BridgeSendResult.SentToIrqDownload(payload)
      } catch (t: Throwable) {
        BridgeSendResult.QueuedForFutureIntegration(
          payload = payload,
          reason = t.message ?: "Saved to local Bridge Queue."
        )
      }
    } else {
      BridgeSendResult.QueuedForFutureIntegration(
        payload = payload,
        reason = "IRQ Download companion app not installed; payload queued safely without session data."
      )
    }
  }

  override fun canDirectDownload(
    url: String,
    mimeType: String?,
    suggestedFileName: String?
  ): DirectDownloadDecision {
    val trimmed = url.trim()
    val uri = runCatching { URI(trimmed) }.getOrNull()
      ?: return DirectDownloadDecision.Blocked("Malformed download URL.")

    if (!uri.scheme.equals("https", ignoreCase = true)) {
      return DirectDownloadDecision.Blocked("Only HTTPS direct downloads are permitted.")
    }

    val host = uri.host?.lowercase().orEmpty()
    if (host.isEmpty()) {
      return DirectDownloadDecision.Blocked("Missing host in download URL.")
    }

    // Never bypass YouTube / GoogleVideo streaming protection or DRM manifests.
    if (BLOCKED_STREAM_HOSTS.any { host == it || host.endsWith(".$it") }) {
      return DirectDownloadDecision.Blocked("Protected media stream hosts cannot be downloaded directly.")
    }

    val pathLower = uri.path?.lowercase().orEmpty()
    if (BLOCKED_STREAM_EXTENSIONS.any { pathLower.endsWith(it) } ||
      pathLower.contains("/videoplayback")
    ) {
      return DirectDownloadDecision.Blocked("Streaming manifests and protected media endpoints are blocked.")
    }

    val normalizedMime = mimeType?.lowercase()?.substringBefore(';')?.trim()
    if (normalizedMime != null && normalizedMime in BLOCKED_MIME_TYPES) {
      return DirectDownloadDecision.Blocked("Streaming manifest MIME type ($normalizedMime) is blocked.")
    }

    val isAllowedMime = normalizedMime == null ||
      ALLOWED_MIME_PREFIXES.any { normalizedMime.startsWith(it) } ||
      normalizedMime in ALLOWED_EXACT_MIMES

    if (!isAllowedMime) {
      return DirectDownloadDecision.Blocked("File type ($normalizedMime) is not on the safe direct-download allowlist.")
    }

    val rawName = suggestedFileName?.takeIf { it.isNotBlank() }
      ?: uri.path?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
      ?: "download_${System.currentTimeMillis()}"
    val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")

    return DirectDownloadDecision.Allowed(
      normalizedUrl = trimmed,
      safeFileName = safeName
    )
  }

  override suspend fun enqueueDirectDownload(
    context: Context,
    url: String,
    suggestedFileName: String?,
    mimeType: String?
  ): DirectDownloadResult = withContext(Dispatchers.IO) {
    when (val decision = canDirectDownload(url, mimeType, suggestedFileName)) {
      is DirectDownloadDecision.Blocked -> DirectDownloadResult.BlockedByPolicy(decision.reason)
      is DirectDownloadDecision.Allowed -> {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
          ?: return@withContext DirectDownloadResult.Failed("System DownloadManager unavailable.")

        try {
          // Strictly cookieless DownloadManager request: no cookies or auth headers attached.
          val request = DownloadManager.Request(Uri.parse(decision.normalizedUrl))
            .setTitle(decision.safeFileName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, decision.safeFileName)
          if (!mimeType.isNullOrBlank()) {
            request.setMimeType(mimeType)
          }
          val id = dm.enqueue(request)
          DirectDownloadResult.Started(downloadId = id, fileName = decision.safeFileName)
        } catch (t: Throwable) {
          DirectDownloadResult.Failed(t.message ?: "Download failed to start.")
        }
      }
    }
  }

  companion object {
    const val ACTION_IRQ_DOWNLOAD_IMPORT = "com.irq.download.ACTION_IMPORT_VIDEO"
    const val EXTRA_VIDEO_ID = "irq.extra.VIDEO_ID"
    const val EXTRA_CANONICAL_URL = "irq.extra.CANONICAL_URL"
    const val EXTRA_SHARE_URL = "irq.extra.SHARE_URL"
    const val EXTRA_VIDEO_TYPE = "irq.extra.VIDEO_TYPE"
    const val EXTRA_TITLE = "irq.extra.TITLE"
    const val EXTRA_AUTHOR_NAME = "irq.extra.AUTHOR_NAME"
    const val EXTRA_THUMBNAIL_URL = "irq.extra.THUMBNAIL_URL"
    const val EXTRA_PREFERRED_QUALITY = "irq.extra.PREFERRED_QUALITY"
    const val EXTRA_PREFERRED_CONTAINER = "irq.extra.PREFERRED_CONTAINER"

    private val BLOCKED_STREAM_HOSTS = setOf(
      "googlevideo.com",
      "youtube.com",
      "m.youtube.com",
      "youtu.be"
    )

    private val BLOCKED_STREAM_EXTENSIONS = setOf(".m3u8", ".mpd", ".ts", ".m4s", ".apk")

    private val BLOCKED_MIME_TYPES = setOf(
      "application/vnd.apple.mpegurl",
      "application/x-mpegurl",
      "application/dash+xml",
      "application/vnd.android.package-archive"
    )

    private val ALLOWED_MIME_PREFIXES = listOf("image/", "audio/", "text/")

    private val ALLOWED_EXACT_MIMES = setOf(
      "application/pdf",
      "application/zip",
      "application/json",
      "application/octet-stream"
    )
  }
}
