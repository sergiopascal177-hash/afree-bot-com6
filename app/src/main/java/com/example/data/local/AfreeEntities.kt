package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "action_logs")
data class ActionLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestamp: Long = System.currentTimeMillis(),
  val actionType: ActionType,
  val detectionMethod: DetectionMethod,
  val videoSignature: String,
  val videoLabel: String,
  val details: String
)

@Entity(tableName = "processed_videos")
data class ProcessedVideoEntity(
  @PrimaryKey val signature: String,
  val label: String,
  val wasLikedByAssistant: Boolean,
  val wasAlreadyLiked: Boolean,
  val firstSeenAt: Long = System.currentTimeMillis(),
  val lastSeenAt: Long = System.currentTimeMillis()
)
