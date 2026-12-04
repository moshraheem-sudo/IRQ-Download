package com.irq.browser.localstorage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
  @Query("SELECT * FROM browsing_history ORDER BY visitedAtEpochMs DESC LIMIT 300")
  fun observeHistory(): Flow<List<HistoryEntryEntity>>

  @Query("SELECT * FROM browsing_history WHERE url = :url ORDER BY visitedAtEpochMs DESC LIMIT 1")
  suspend fun findLatestByUrl(url: String): HistoryEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: HistoryEntryEntity)

  @Query("DELETE FROM browsing_history WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM browsing_history")
  suspend fun clearAll()
}

@Dao
interface BookmarkDao {
  @Query("SELECT * FROM bookmarks ORDER BY createdAtEpochMs DESC")
  fun observeBookmarks(): Flow<List<BookmarkEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE url = :url)")
  fun observeIsBookmarked(url: String): Flow<Boolean>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE url = :url")
  suspend fun deleteByUrl(url: String)
}

@Dao
interface BridgeQueueDao {
  @Query("SELECT * FROM bridge_queue ORDER BY createdAtEpochMs DESC LIMIT 200")
  fun observeQueue(): Flow<List<BridgeQueueEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(item: BridgeQueueEntity)

  @Query("DELETE FROM bridge_queue WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM bridge_queue")
  suspend fun clearAll()
}
