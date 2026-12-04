package com.irq.browser.downloadbridge

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.irq.browser.urldetector.YouTubeVideoUrlDetector
import com.irq.browser.videometadata.VideoMetadata
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultDownloadBridgeTest {

  private val bridge = DefaultDownloadBridge()
  private val detector = YouTubeVideoUrlDetector()

  @Test
  fun `builds sanitized payload and queues when IRQ Download is not installed`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val videoInfo = detector.detect("https://m.youtube.com/watch?v=dQw4w9WgXcQ&si=secret")!!
    val metadata = VideoMetadata(
      videoId = videoInfo.videoId,
      title = "Sample Video",
      authorName = "Channel",
      authorUrl = "https://www.youtube.com/@channel",
      thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      canonicalUrl = videoInfo.canonicalUrl,
      videoType = videoInfo.type
    )

    val payload = bridge.buildSanitizedPayload(
      videoInfo = videoInfo,
      metadata = metadata,
      preferredQuality = DownloadQualityPreset.FHD_1080P
    )
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", payload.canonicalUrl)
    assertEquals("Sample Video", payload.title)
    assertEquals(DownloadQualityPreset.FHD_1080P, payload.preferredQuality)

    val audioPayload = bridge.buildSanitizedPayload(
      videoInfo = videoInfo,
      metadata = metadata,
      preferredQuality = DownloadQualityPreset.AUDIO_ONLY
    )
    assertEquals("M4A", audioPayload.preferredQuality.containerLabel)
    assertTrue(audioPayload.preferredQuality.isAudioOnly)

    val sendResult = bridge.sendToBridge(context, payload)
    assertTrue(sendResult is BridgeSendResult.QueuedForFutureIntegration)
  }

  @Test
  fun `direct download policy blocks protected streams and allows safe HTTPS PDF`() {
    val blockedStream = bridge.canDirectDownload(
      url = "https://rr1---sn-abc.googlevideo.com/videoplayback?id=123",
      mimeType = "video/mp4"
    )
    assertTrue(blockedStream is DirectDownloadDecision.Blocked)

    val blockedManifest = bridge.canDirectDownload(
      url = "https://cdn.example.com/stream/master.m3u8",
      mimeType = "application/vnd.apple.mpegurl"
    )
    assertTrue(blockedManifest is DirectDownloadDecision.Blocked)

    val blockedHttp = bridge.canDirectDownload(
      url = "http://example.com/file.pdf",
      mimeType = "application/pdf"
    )
    assertTrue(blockedHttp is DirectDownloadDecision.Blocked)

    val allowedPdf = bridge.canDirectDownload(
      url = "https://example.com/docs/guide.pdf",
      mimeType = "application/pdf"
    )
    assertTrue(allowedPdf is DirectDownloadDecision.Allowed)
    assertEquals("guide.pdf", (allowedPdf as DirectDownloadDecision.Allowed).safeFileName)
  }
}
