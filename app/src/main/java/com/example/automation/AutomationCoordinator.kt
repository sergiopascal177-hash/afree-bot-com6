package com.example.automation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AutomationPhase(val labelFr: String) {
  IDLE("En pause"),
  WAITING_FOR_AFREE("En attente de l'application Afree…"),
  WATCHING("Visionnage en cours"),
  ANALYZING_LIKE("Analyse du bouton Like…"),
  SCROLLING("Défilement vers la vidéo suivante…"),
  RATE_LIMITED("Pause de sécurité (limite atteinte)")
}

data class AutomationLiveStatus(
  val isRunning: Boolean = false,
  val isAccessibilityConnected: Boolean = false,
  val isTargetAppActive: Boolean = false,
  val activeForegroundPackage: String? = null,
  val phase: AutomationPhase = AutomationPhase.IDLE,
  val currentVideoLabel: String = "Aucune vidéo détectée",
  val secondsRemaining: Int = 0,
  val totalWatchSeconds: Int = 5,
  val lastActionNote: String = "Prêt à démarrer avec votre autorisation."
)

object AutomationCoordinator {
  private val _liveStatus = MutableStateFlow(AutomationLiveStatus())
  val liveStatus: StateFlow<AutomationLiveStatus> = _liveStatus.asStateFlow()

  private var onStartRequestedListener: (() -> Unit)? = null
  private var onStopRequestedListener: (() -> Unit)? = null

  fun registerServiceCallbacks(onStart: () -> Unit, onStop: () -> Unit) {
    onStartRequestedListener = onStart
    onStopRequestedListener = onStop
  }

  fun clearServiceCallbacks() {
    onStartRequestedListener = null
    onStopRequestedListener = null
  }

  fun setAccessibilityConnected(connected: Boolean) {
    _liveStatus.update { state ->
      if (!connected) {
        state.copy(
          isAccessibilityConnected = false,
          isRunning = false,
          isTargetAppActive = false,
          phase = AutomationPhase.IDLE,
          secondsRemaining = 0,
          lastActionNote = "Service d'accessibilité désactivé."
        )
      } else {
        state.copy(
          isAccessibilityConnected = true,
          lastActionNote = "Service d'accessibilité connecté."
        )
      }
    }
  }

  fun requestStart(totalWatchSeconds: Int) {
    _liveStatus.update {
      it.copy(
        isRunning = true,
        phase = AutomationPhase.WAITING_FOR_AFREE,
        totalWatchSeconds = totalWatchSeconds,
        secondsRemaining = 0,
        lastActionNote = "Automatisation activée. Ouvrez Afree pour commencer."
      )
    }
    onStartRequestedListener?.invoke()
  }

  fun requestStop(reason: String = "Automatisation arrêtée par l'utilisateur.") {
    _liveStatus.update {
      it.copy(
        isRunning = false,
        phase = AutomationPhase.IDLE,
        secondsRemaining = 0,
        lastActionNote = reason
      )
    }
    onStopRequestedListener?.invoke()
  }

  fun updateState(transform: (AutomationLiveStatus) -> AutomationLiveStatus) {
    _liveStatus.update(transform)
  }
}
