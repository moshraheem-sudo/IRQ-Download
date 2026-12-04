package com.irq.browser.localstorage

import com.irq.browser.downloadbridge.BridgeExportPayload
import kotlinx.coroutines.flow.Flow

class BrowserHistoryRepository(
  private val historyDao: HistoryDao
) {
  val history: Flow<List<HistoryEntryEntity>> = historyDao.observeHistory()

  suspend fun recordVisit(url: String, title: String, videoId: String?) {
    if (!url.startsWith("http://", ignoreCase = true) &&
      !url.startsWith("https://", ignoreCase = true)
    ) {
      return
    }
    val latest = historyDao.findLatestByUrl(url)
    val now = System.currentTimeMillis()
    // Deduplicate rapid SPA title updates for the same URL within 15 seconds.
    if (latest != null && now - latest.visitedAtEpochMs < 15_000L) {
      historyDao.insert(latest.copy(title = title.ifBlank { latest.title }, videoId = videoId ?: latest.videoId))
    } else {
      historyDao.insert(
        HistoryEntryEntity(
          url = url,
          title = title.ifBlank { url },
          videoId = videoId,
          visitedAtEpochMs = now
        )
      )
    }
  }

  suspend fun deleteEntry(id: Long) = historyDao.deleteById(id)

  suspend fun clearAll() = historyDao.clearAll()
}

class BookmarkRepository(
  private val bookmarkDao: BookmarkDao
) {
  val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeBookmarks()

  fun observeIsBookmarked(url: String): Flow<Boolean> = bookmarkDao.observeIsBookmarked(url)

  suspend fun saveBookmark(
    url: String,
    title: String,
    videoId: String?,
    thumbnailUrl: String?
  ) {
    bookmarkDao.upsert(
      BookmarkEntity(
        url = url,
        title = title.ifBlank { url },
        videoId = videoId,
        thumbnailUrl = thumbnailUrl
      )
    )
  }

  suspend fun removeBookmark(url: String) = bookmarkDao.deleteByUrl(url)
}

class BridgeQueueRepository(
  private val bridgeQueueDao: BridgeQueueDao
) {
  val queue: Flow<List<BridgeQueueEntity>> = bridgeQueueDao.observeQueue()

  suspend fun recordPayload(payload: BridgeExportPayload, status: String) {
    bridgeQueueDao.insert(
      BridgeQueueEntity(
        videoId = payload.videoId,
        canonicalUrl = payload.canonicalUrl,
        shareUrl = payload.shareUrl,
        videoType = payload.videoType.name,
        title = payload.title,
        authorName = payload.authorName,
        thumbnailUrl = payload.thumbnailUrl,
        status = status,
        preferredQuality = payload.preferredQuality.name,
        createdAtEpochMs = payload.createdAtEpochMs
      )
    )
  }

  suspend fun deleteItem(id: Long) = bridgeQueueDao.deleteById(id)

  suspend fun clearAll() = bridgeQueueDao.clearAll()
}
