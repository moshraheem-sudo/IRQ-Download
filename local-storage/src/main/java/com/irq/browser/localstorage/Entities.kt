package com.irq.browser.localstorage

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "browsing_history",
  indices = [Index(value = ["visitedAtEpochMs"])]
)
data class HistoryEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val url: String,
  val title: String,
  val videoId: String? = null,
  val visitedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val url: String,
  val title: String,
  val videoId: String? = null,
  val thumbnailUrl: String? = null,
  val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "bridge_queue",
  indices = [Index(value = ["createdAtEpochMs"])]
)
data class BridgeQueueEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val videoId: String,
  val canonicalUrl: String,
  val shareUrl: String,
  val videoType: String,
  val title: String?,
  val authorName: String?,
  val thumbnailUrl: String?,
  val status: String,
  val preferredQuality: String = "HD_720P",
  val createdAtEpochMs: Long = System.currentTimeMillis()
)
