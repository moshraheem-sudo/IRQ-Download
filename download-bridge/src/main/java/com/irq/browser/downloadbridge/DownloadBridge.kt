package com.irq.browser.downloadbridge

import android.content.Context
import com.irq.browser.urldetector.VideoUrlInfo
import com.irq.browser.videometadata.VideoMetadata

/**
 * Public integration contract between IRQ Browser and the future IRQ Download application.
 */
interface DownloadBridge {
  fun buildSanitizedPayload(
    videoInfo: VideoUrlInfo,
    metadata: VideoMetadata?,
    preferredQuality: DownloadQualityPreset = DownloadQualityPreset.HD_720P
  ): BridgeExportPayload

  suspend fun sendToBridge(
    context: Context,
    payload: BridgeExportPayload
  ): BridgeSendResult

  fun canDirectDownload(
    url: String,
    mimeType: String?,
    suggestedFileName: String? = null
  ): DirectDownloadDecision

  suspend fun enqueueDirectDownload(
    context: Context,
    url: String,
    suggestedFileName: String?,
    mimeType: String?
  ): DirectDownloadResult
}
