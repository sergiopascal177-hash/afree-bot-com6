package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class AfreeTypeConverters {
  @TypeConverter fun fromActionType(value: ActionType): String = value.name

  @TypeConverter fun toActionType(value: String): ActionType = ActionType.valueOf(value)

  @TypeConverter fun fromDetectionMethod(value: DetectionMethod): String = value.name

  @TypeConverter fun toDetectionMethod(value: String): DetectionMethod = DetectionMethod.valueOf(value)
}

@Database(
  entities = [ActionLogEntity::class, ProcessedVideoEntity::class],
  version = 1,
  exportSchema = false
)
@TypeConverters(AfreeTypeConverters::class)
abstract class AfreeDatabase : RoomDatabase() {
  abstract fun actionLogDao(): ActionLogDao

  abstract fun processedVideoDao(): ProcessedVideoDao

  companion object {
    fun build(context: Context): AfreeDatabase =
      Room.databaseBuilder(context.applicationContext, AfreeDatabase::class.java, "afree_auto_like.db")
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
  }
}
