package com.irq.browser.urldetector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeVideoUrlDetectorTest {

  private val detector = YouTubeVideoUrlDetector()

  @Test
  fun `detects standard watch url and strips tracking params`() {
    val result = detector.detect(
      "https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=abc123&pp=ygUK&feature=share&t=42s"
    )
    assertNotNull(result)
    assertEquals("dQw4w9WgXcQ", result?.videoId)
    assertEquals(VideoType.WATCH, result?.type)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", result?.canonicalUrl)
    assertEquals("https://youtu.be/dQw4w9WgXcQ", result?.shareUrl)
    assertEquals(42L, result?.startSeconds)
    assertEquals(listOf("si", "pp", "feature"), result?.strippedTrackingParams)
  }

  @Test
  fun `detects mobile youtube watch url`() {
    val result = detector.detect("https://m.youtube.com/watch?v=9bZkp7q19f0&utm_source=web")
    assertNotNull(result)
    assertEquals("9bZkp7q19f0", result?.videoId)
    assertEquals(VideoType.WATCH, result?.type)
    assertEquals("https://www.youtube.com/watch?v=9bZkp7q19f0", result?.canonicalUrl)
  }

  @Test
  fun `detects youtube shorts url`() {
    val result = detector.detect("https://www.youtube.com/shorts/aqz-KE-bpKQ?si=xyz999")
    assertNotNull(result)
    assertEquals("aqz-KE-bpKQ", result?.videoId)
    assertEquals(VideoType.SHORTS, result?.type)
    assertEquals("https://www.youtube.com/shorts/aqz-KE-bpKQ", result?.canonicalUrl)
  }

  @Test
  fun `detects youtube live url`() {
    val result = detector.detect("https://m.youtube.com/live/jfKfPfyJRdk?feature=shared")
    assertNotNull(result)
    assertEquals("jfKfPfyJRdk", result?.videoId)
    assertEquals(VideoType.LIVE, result?.type)
    assertEquals("https://www.youtube.com/live/jfKfPfyJRdk", result?.canonicalUrl)
  }

  @Test
  fun `detects youtu be short link`() {
    val result = detector.detect("https://youtu.be/M7lc1UVf-VE?si=track123&t=1m30s")
    assertNotNull(result)
    assertEquals("M7lc1UVf-VE", result?.videoId)
    assertEquals(VideoType.SHORT_LINK, result?.type)
    assertEquals("https://www.youtube.com/watch?v=M7lc1UVf-VE", result?.canonicalUrl)
    assertEquals(90L, result?.startSeconds)
  }

  @Test
  fun `ignores non video youtube pages and non youtube domains`() {
    assertNull(detector.detect("https://m.youtube.com/"))
    assertNull(detector.detect("https://m.youtube.com/results?search_query=kotlin"))
    assertNull(detector.detect("https://www.youtube.com/@AndroidDevelopers"))
    assertNull(detector.detect("https://example.com/watch?v=dQw4w9WgXcQ"))
    assertNull(detector.detect("https://www.youtube.com/watch?v=too_short"))
  }

  @Test
  fun `recognizes youtube host and normalizes search url`() {
    assertTrue(detector.isSupportedYouTubeUrl("https://m.youtube.com/feed/subscriptions"))
    assertFalse(detector.isSupportedYouTubeUrl("https://evil-youtube.com/watch?v=dQw4w9WgXcQ"))
    val normalized = detector.normalizeUrl("https://m.youtube.com/results?search_query=compose&si=bad")
    assertEquals("https://m.youtube.com/results?search_query=compose", normalized)
  }

  @Test
  fun `detects spa hash watch urls, path watch, music, nocookie embed, and deep links`() {
    val hashWatch = detector.detect("https://m.youtube.com/#/watch?v=dQw4w9WgXcQ&si=spa")
    assertNotNull(hashWatch)
    assertEquals("dQw4w9WgXcQ", hashWatch?.videoId)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", hashWatch?.canonicalUrl)

    val pathWatch = detector.detect("https://www.youtube.com/watch/9bZkp7q19f0")
    assertNotNull(pathWatch)
    assertEquals("9bZkp7q19f0", pathWatch?.videoId)

    val musicWatch = detector.detect("https://music.youtube.com/watch?v=jfKfPfyJRdk&feature=share")
    assertNotNull(musicWatch)
    assertEquals("jfKfPfyJRdk", musicWatch?.videoId)

    val nocookieEmbed = detector.detect("https://www.youtube-nocookie.com/embed/M7lc1UVf-VE")
    assertNotNull(nocookieEmbed)
    assertEquals(VideoType.EMBED, nocookieEmbed?.type)

    val deepLink = detector.detect("vnd.youtube:dQw4w9WgXcQ?t=15")
    assertNotNull(deepLink)
    assertEquals("dQw4w9WgXcQ", deepLink?.videoId)
    assertEquals(15L, deepLink?.startSeconds)

    val googleWrapper = detector.detect("https://www.google.com/url?q=https://youtu.be/aqz-KE-bpKQ")
    assertNotNull(googleWrapper)
    assertEquals("aqz-KE-bpKQ", googleWrapper?.videoId)

    val schemeless = detector.detect("youtu.be/dQw4w9WgXcQ")
    assertNotNull(schemeless)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", schemeless?.canonicalUrl)
  }
}
