package com.example.data

import com.example.data.local.ActionLogDao
import com.example.data.local.ActionLogEntity
import com.example.data.local.ActionType
import com.example.data.local.DetectionMethod
import com.example.data.local.ProcessedVideoDao
import com.example.data.local.ProcessedVideoEntity
import kotlinx.coroutines.flow.Flow

class AutomationRepository(
  private val actionLogDao: ActionLogDao,
  private val processedVideoDao: ProcessedVideoDao
) {
  val recentLogs: Flow<List<ActionLogEntity>> = actionLogDao.observeRecentLogs(120)
  val videosWatchedCount: Flow<Int> = actionLogDao.observeVideosWatchedCount()
  val likesPerformedCount: Flow<Int> = actionLogDao.observeLikesPerformedCount()
  val alreadyLikedCount: Flow<Int> = actionLogDao.observeAlreadyLikedCount()
  val uniqueProcessedCount: Flow<Int> = processedVideoDao.observeProcessedCount()

  suspend fun findProcessedVideo(signature: String): ProcessedVideoEntity? =
    processedVideoDao.findBySignature(signature)

  suspend fun markVideoProcessed(
    signature: String,
    label: String,
    wasLikedByAssistant: Boolean,
    wasAlreadyLiked: Boolean
  ) {
    val existing = processedVideoDao.findBySignature(signature)
    val now = System.currentTimeMillis()
    processedVideoDao.upsert(
      ProcessedVideoEntity(
        signature = signature,
        label = label.ifBlank { existing?.label ?: "Vidéo Afree" },
        wasLikedByAssistant = wasLikedByAssistant || (existing?.wasLikedByAssistant == true),
        wasAlreadyLiked = wasAlreadyLiked || (existing?.wasAlreadyLiked == true),
        firstSeenAt = existing?.firstSeenAt ?: now,
        lastSeenAt = now
      )
    )
  }

  suspend fun logAction(
    actionType: ActionType,
    detectionMethod: DetectionMethod,
    videoSignature: String,
    videoLabel: String,
    details: String
  ) {
    actionLogDao.insertLog(
      ActionLogEntity(
        actionType = actionType,
        detectionMethod = detectionMethod,
        videoSignature = videoSignature,
        videoLabel = videoLabel,
        details = details
      )
    )
  }

  suspend fun clearHistory() {
    actionLogDao.clearAllLogs()
  }

  suspend fun clearAllData() {
    actionLogDao.clearAllLogs()
    processedVideoDao.clearAll()
  }
}
