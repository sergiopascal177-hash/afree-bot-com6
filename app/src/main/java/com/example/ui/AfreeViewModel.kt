package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AfreeAutoLikeApp
import com.example.automation.AutomationCoordinator
import com.example.automation.AutomationLiveStatus
import com.example.data.local.ActionLogEntity
import com.example.data.local.AutomationSettings
import com.example.data.local.ScrollSpeed
import com.example.service.AccessibilityHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AfreeUiState(
  val settings: AutomationSettings = AutomationSettings(),
  val liveStatus: AutomationLiveStatus = AutomationLiveStatus(),
  val isSystemAccessibilityEnabled: Boolean = false,
  val videosWatchedCount: Int = 0,
  val likesPerformedCount: Int = 0,
  val alreadyLikedCount: Int = 0,
  val uniqueProcessedCount: Int = 0,
  val actionLogs: List<ActionLogEntity> = emptyList()
)

class AfreeViewModel(application: Application) : AndroidViewModel(application) {

  private val container = (application as AfreeAutoLikeApp).container
  private val settingsRepo = container.settingsRepository
  private val automationRepo = container.automationRepository

  private val systemAccessibilityEnabledFlow =
    MutableStateFlow(AccessibilityHelper.isAccessibilityServiceEnabled(application))

  private val statsFlow =
    combine(
      automationRepo.videosWatchedCount,
      automationRepo.likesPerformedCount,
      automationRepo.alreadyLikedCount,
      automationRepo.uniqueProcessedCount
    ) { watched, likes, alreadyLiked, unique ->
      intArrayOf(watched, likes, alreadyLiked, unique)
    }

  val uiState: StateFlow<AfreeUiState> =
    combine(
        settingsRepo.settingsFlow,
        AutomationCoordinator.liveStatus,
        systemAccessibilityEnabledFlow,
        statsFlow,
        automationRepo.recentLogs
      ) { settings, live, sysAccessEnabled, stats, logs ->
        AfreeUiState(
          settings = settings,
          liveStatus = live,
          isSystemAccessibilityEnabled = sysAccessEnabled || live.isAccessibilityConnected,
          videosWatchedCount = stats[0],
          likesPerformedCount = stats[1],
          alreadyLikedCount = stats[2],
          uniqueProcessedCount = stats[3],
          actionLogs = logs
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AfreeUiState()
      )

  fun refreshSystemAccessibilityStatus() {
    val enabled = AccessibilityHelper.isAccessibilityServiceEnabled(getApplication())
    systemAccessibilityEnabledFlow.value = enabled
    if (enabled && !AutomationCoordinator.liveStatus.value.isAccessibilityConnected) {
      AutomationCoordinator.setAccessibilityConnected(true)
    }
  }

  fun onStartClicked() {
    val current = uiState.value
    if (!current.settings.userConsentAccepted || !current.isSystemAccessibilityEnabled) {
      return
    }
    AutomationCoordinator.requestStart(current.settings.watchDurationSeconds)
  }

  fun onStopClicked() {
    AutomationCoordinator.requestStop("Arrêt manuel depuis le tableau de bord.")
  }

  fun setUserConsentAccepted(accepted: Boolean) {
    viewModelScope.launch {
      settingsRepo.setUserConsentAccepted(accepted)
      if (!accepted && AutomationCoordinator.liveStatus.value.isRunning) {
        AutomationCoordinator.requestStop("Autorisation retirée par l'utilisateur.")
      }
    }
  }

  fun setWatchDurationSeconds(seconds: Int) {
    viewModelScope.launch { settingsRepo.setWatchDurationSeconds(seconds) }
  }

  fun setScrollSpeed(speed: ScrollSpeed) {
    viewModelScope.launch { settingsRepo.setScrollSpeed(speed) }
  }

  fun setAutoLikeEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setAutoLikeEnabled(enabled) }
  }

  fun setAutoScrollEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setAutoScrollEnabled(enabled) }
  }

  fun setVisualRecognitionEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setVisualRecognitionEnabled(enabled) }
  }

  fun setTargetPackageFilter(filter: String) {
    viewModelScope.launch { settingsRepo.setTargetPackageFilter(filter) }
  }

  fun clearHistory() {
    viewModelScope.launch { automationRepo.clearHistory() }
  }

  fun resetAllCountersAndCache() {
    viewModelScope.launch { automationRepo.clearAllData() }
  }
}
