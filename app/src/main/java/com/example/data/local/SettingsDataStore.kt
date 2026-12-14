package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "afree_settings")

enum class ScrollSpeed(
  val labelFr: String,
  val swipeDurationMs: Long,
  val postScrollSettleMs: Long
) {
  LENT(labelFr = "Lent", swipeDurationMs = 720L, postScrollSettleMs = 950L),
  NORMAL(labelFr = "Normal", swipeDurationMs = 430L, postScrollSettleMs = 700L),
  RAPIDE(labelFr = "Rapide", swipeDurationMs = 240L, postScrollSettleMs = 500L)
}

data class AutomationSettings(
  val watchDurationSeconds: Int = 5,
  val scrollSpeed: ScrollSpeed = ScrollSpeed.NORMAL,
  val autoLikeEnabled: Boolean = true,
  val autoScrollEnabled: Boolean = true,
  val visualRecognitionEnabled: Boolean = true,
  val targetPackageFilter: String = "afree",
  val userConsentAccepted: Boolean = false
)

class SettingsRepository(private val context: Context) {

  private object Keys {
    val WATCH_DURATION_SECONDS = intPreferencesKey("watch_duration_seconds")
    val SCROLL_SPEED = stringPreferencesKey("scroll_speed")
    val AUTO_LIKE_ENABLED = booleanPreferencesKey("auto_like_enabled")
    val AUTO_SCROLL_ENABLED = booleanPreferencesKey("auto_scroll_enabled")
    val VISUAL_RECOGNITION_ENABLED = booleanPreferencesKey("visual_recognition_enabled")
    val TARGET_PACKAGE_FILTER = stringPreferencesKey("target_package_filter")
    val USER_CONSENT_ACCEPTED = booleanPreferencesKey("user_consent_accepted")
  }

  val settingsFlow: Flow<AutomationSettings> =
    context.settingsDataStore.data.map { prefs ->
      val speedName = prefs[Keys.SCROLL_SPEED] ?: ScrollSpeed.NORMAL.name
      val parsedSpeed =
        runCatching { ScrollSpeed.valueOf(speedName) }.getOrDefault(ScrollSpeed.NORMAL)
      AutomationSettings(
        watchDurationSeconds = (prefs[Keys.WATCH_DURATION_SECONDS] ?: 5).coerceIn(2, 30),
        scrollSpeed = parsedSpeed,
        autoLikeEnabled = prefs[Keys.AUTO_LIKE_ENABLED] ?: true,
        autoScrollEnabled = prefs[Keys.AUTO_SCROLL_ENABLED] ?: true,
        visualRecognitionEnabled = prefs[Keys.VISUAL_RECOGNITION_ENABLED] ?: true,
        targetPackageFilter = prefs[Keys.TARGET_PACKAGE_FILTER]?.ifBlank { "afree" } ?: "afree",
        userConsentAccepted = prefs[Keys.USER_CONSENT_ACCEPTED] ?: false
      )
    }

  suspend fun setWatchDurationSeconds(seconds: Int) {
    context.settingsDataStore.edit { it[Keys.WATCH_DURATION_SECONDS] = seconds.coerceIn(2, 30) }
  }

  suspend fun setScrollSpeed(speed: ScrollSpeed) {
    context.settingsDataStore.edit { it[Keys.SCROLL_SPEED] = speed.name }
  }

  suspend fun setAutoLikeEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.AUTO_LIKE_ENABLED] = enabled }
  }

  suspend fun setAutoScrollEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.AUTO_SCROLL_ENABLED] = enabled }
  }

  suspend fun setVisualRecognitionEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.VISUAL_RECOGNITION_ENABLED] = enabled }
  }

  suspend fun setTargetPackageFilter(filter: String) {
    context.settingsDataStore.edit {
      it[Keys.TARGET_PACKAGE_FILTER] = filter.trim().ifBlank { "afree" }
    }
  }

  suspend fun setUserConsentAccepted(accepted: Boolean) {
    context.settingsDataStore.edit { it[Keys.USER_CONSENT_ACCEPTED] = accepted }
  }
}
