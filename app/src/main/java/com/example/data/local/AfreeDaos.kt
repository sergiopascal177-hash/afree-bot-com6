package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActionLogDao {
  @Query("SELECT * FROM action_logs ORDER BY timestamp DESC, id DESC LIMIT :limit")
  fun observeRecentLogs(limit: Int = 100): Flow<List<ActionLogEntity>>

  @Query("SELECT COUNT(*) FROM action_logs WHERE actionType = 'NEW_VIDEO'")
  fun observeVideosWatchedCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM action_logs WHERE actionType = 'LIKED'")
  fun observeLikesPerformedCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM action_logs WHERE actionType = 'ALREADY_LIKED'")
  fun observeAlreadyLikedCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: ActionLogEntity)

  @Query("DELETE FROM action_logs")
  suspend fun clearAllLogs()
}

@Dao
interface ProcessedVideoDao {
  @Query("SELECT * FROM processed_videos WHERE signature = :signature LIMIT 1")
  suspend fun findBySignature(signature: String): ProcessedVideoEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(video: ProcessedVideoEntity)

  @Query("SELECT COUNT(*) FROM processed_videos")
  fun observeProcessedCount(): Flow<Int>

  @Query("DELETE FROM processed_videos")
  suspend fun clearAll()
}
