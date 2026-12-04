package com.irq.browser.localstorage

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.irq.browser.downloadbridge.BridgeExportPayload
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.urldetector.VideoType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrowserDatabaseTest {

  private lateinit var db: BrowserDatabase
  private lateinit var historyRepo: BrowserHistoryRepository
  private lateinit var bookmarkRepo: BookmarkRepository
  private lateinit var bridgeQueueRepo: BridgeQueueRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, BrowserDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    historyRepo = BrowserHistoryRepository(db.historyDao())
    bookmarkRepo = BookmarkRepository(db.bookmarkDao())
    bridgeQueueRepo = BridgeQueueRepository(db.bridgeQueueDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `records history, bookmarks, and sanitized bridge queue items`() = runTest {
    historyRepo.recordVisit("https://m.youtube.com/watch?v=dQw4w9WgXcQ", "Test Video", "dQw4w9WgXcQ")
    val historyItems = historyRepo.history.first()
    assertEquals(1, historyItems.size)
    assertEquals("dQw4w9WgXcQ", historyItems.first().videoId)

    bookmarkRepo.saveBookmark(
      url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      title = "Bookmarked Video",
      videoId = "dQw4w9WgXcQ",
      thumbnailUrl = null
    )
    assertTrue(bookmarkRepo.observeIsBookmarked("https://www.youtube.com/watch?v=dQw4w9WgXcQ").first())
    bookmarkRepo.removeBookmark("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
    assertFalse(bookmarkRepo.observeIsBookmarked("https://www.youtube.com/watch?v=dQw4w9WgXcQ").first())

    bridgeQueueRepo.recordPayload(
      BridgeExportPayload(
        videoId = "dQw4w9WgXcQ",
        canonicalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        shareUrl = "https://youtu.be/dQw4w9WgXcQ",
        videoType = VideoType.WATCH,
        title = "Queued Video",
        authorName = "Channel",
        thumbnailUrl = null,
        preferredQuality = DownloadQualityPreset.FHD_1080P
      ),
      status = "QUEUED"
    )
    val queued = bridgeQueueRepo.queue.first()
    assertEquals(1, queued.size)
    assertEquals("FHD_1080P", queued.first().preferredQuality)
  }
}
