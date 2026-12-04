package com.irq.browser.videometadata

import com.irq.browser.urldetector.YouTubeVideoUrlDetector
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class YouTubeOEmbedMetadataResolverTest {

  private lateinit var mockWebServer: MockWebServer
  private lateinit var resolver: YouTubeOEmbedMetadataResolver
  private val detector = YouTubeVideoUrlDetector()

  @Before
  fun setUp() {
    mockWebServer = MockWebServer()
    mockWebServer.start()
    resolver = YouTubeOEmbedMetadataResolver(
      baseUrl = mockWebServer.url("/").toString()
    )
  }

  @After
  fun tearDown() {
    mockWebServer.shutdown()
  }

  @Test
  fun `resolves oembed metadata without sending cookies or auth headers and caches result`() = runTest {
    mockWebServer.enqueue(
      MockResponse()
        .setResponseCode(200)
        .setBody(
          """
          {
            "title": "Kotlin Multiplatform Deep Dive",
            "author_name": "Android Developers",
            "author_url": "https://www.youtube.com/@AndroidDevelopers",
            "provider_name": "YouTube",
            "thumbnail_url": "http://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            "width": 200,
            "height": 113
          }
          """.trimIndent()
        )
    )

    val videoInfo = detector.detect("https://m.youtube.com/watch?v=dQw4w9WgXcQ&si=track")!!
    val result = resolver.resolve(videoInfo)

    assertTrue(result is MetadataResolutionResult.Success)
    val metadata = (result as MetadataResolutionResult.Success).metadata
    assertEquals("Kotlin Multiplatform Deep Dive", metadata.title)
    assertEquals("Android Developers", metadata.authorName)
    assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", metadata.thumbnailUrl)

    val recordedRequest = mockWebServer.takeRequest()
    assertNull(recordedRequest.getHeader("Cookie"))
    assertNull(recordedRequest.getHeader("Authorization"))

    // Second resolve uses in-memory cache without issuing a second HTTP call.
    val cachedResult = resolver.resolve(videoInfo)
    assertTrue(cachedResult is MetadataResolutionResult.Success)
    assertEquals(1, mockWebServer.requestCount)
  }

  @Test
  fun `returns unavailable on 404 or private video`() = runTest {
    mockWebServer.enqueue(MockResponse().setResponseCode(404))
    val videoInfo = detector.detect("https://youtu.be/9bZkp7q19f0")!!

    val result = resolver.resolve(videoInfo)
    assertTrue(result is MetadataResolutionResult.Unavailable)
  }
}
