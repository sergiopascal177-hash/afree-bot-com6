package com.example.service

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.AfreeAutoLikeApp
import com.example.MainActivity
import com.example.R
import com.example.automation.AfreeNodeInspector
import com.example.automation.AutomationCoordinator
import com.example.automation.AutomationPhase
import com.example.automation.ExplicitLikeState
import com.example.automation.LikeNodeCandidate
import com.example.automation.VisualLikeAnalyzer
import com.example.automation.WindowInspectionResult
import com.example.data.AutomationRepository
import com.example.data.local.ActionType
import com.example.data.local.AutomationSettings
import com.example.data.local.DetectionMethod
import com.example.data.local.ScrollSpeed
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AfreeAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var automationLoopJob: Job? = null

  private lateinit var settingsRepository: SettingsRepository
  private lateinit var automationRepository: AutomationRepository

  private var latestSettings: AutomationSettings = AutomationSettings()
  private var currentForegroundPackage: String? = null
  private val sessionLikedSignatures = mutableSetOf<String>()
  private var lastProcessedSignature: String? = null
  private var lastLikeActionAtMs: Long = 0L
  private var consecutiveFailures: Int = 0

  override fun onCreate() {
    super.onCreate()
    val container = (application as AfreeAutoLikeApp).container
    settingsRepository = container.settingsRepository
    automationRepository = container.automationRepository

    ensureNotificationChannel()

    serviceScope.launch {
      settingsRepository.settingsFlow.collect { settings ->
        latestSettings = settings
        if (!settings.userConsentAccepted && AutomationCoordinator.liveStatus.value.isRunning) {
          AutomationCoordinator.requestStop("Autorisation révoquée dans les paramètres.")
        }
      }
    }
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    AutomationCoordinator.setAccessibilityConnected(true)
    AutomationCoordinator.registerServiceCallbacks(
      onStart = { startAutomationLoop() },
      onStop = { stopAutomationLoop(logStop = true) }
    )
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    val pkg = event?.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
    currentForegroundPackage = pkg
    val isTarget = AccessibilityHelper.matchesTargetPackage(pkg, latestSettings.targetPackageFilter)
    AutomationCoordinator.updateState {
      it.copy(
        activeForegroundPackage = pkg,
        isTargetAppActive = isTarget
      )
    }
  }

  override fun onInterrupt() {
    stopAutomationLoop(logStop = true)
  }

  override fun onUnbind(intent: Intent?): Boolean {
    stopAutomationLoop(logStop = false)
    AutomationCoordinator.clearServiceCallbacks()
    AutomationCoordinator.setAccessibilityConnected(false)
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    stopAutomationLoop(logStop = false)
    AutomationCoordinator.clearServiceCallbacks()
    AutomationCoordinator.setAccessibilityConnected(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startAutomationLoop() {
    if (automationLoopJob?.isActive == true) return
    consecutiveFailures = 0
    lastProcessedSignature = null

    automationLoopJob =
      serviceScope.launch {
        val currentSettings = settingsRepository.settingsFlow.first()
        latestSettings = currentSettings

        if (!currentSettings.userConsentAccepted) {
          AutomationCoordinator.requestStop("Autorisation explicite requise avant de démarrer.")
          return@launch
        }

        automationRepository.logAction(
          actionType = ActionType.STARTED,
          detectionMethod = DetectionMethod.SYSTEM,
          videoSignature = "session",
          videoLabel = "Assistant Afree Auto Like",
          details =
            "Visionnage ${currentSettings.watchDurationSeconds}s • Scroll ${currentSettings.scrollSpeed.labelFr}"
        )
        postTransparentNotification("En attente d'Afree…")

        try {
          while (isActive && AutomationCoordinator.liveStatus.value.isRunning) {
            val settings = latestSettings
            if (!settings.userConsentAccepted) {
              AutomationCoordinator.requestStop("Autorisation utilisateur désactivée.")
              break
            }

            val root = rootInActiveWindow
            val pkg = root?.packageName?.toString() ?: currentForegroundPackage
            val isAfreeActive =
              AccessibilityHelper.matchesTargetPackage(pkg, settings.targetPackageFilter)

            if (root == null || !isAfreeActive) {
              AutomationCoordinator.updateState {
                it.copy(
                  isTargetAppActive = false,
                  activeForegroundPackage = pkg,
                  phase = AutomationPhase.WAITING_FOR_AFREE,
                  secondsRemaining = 0,
                  lastActionNote = "Ouvrez ou affichez l'application Afree pour continuer."
                )
              }
              postTransparentNotification("En attente d'Afree…")
              delay(850L)
              continue
            }

            val (screenW, screenH) = getScreenDimensions()
            val inspection =
              try {
                AfreeNodeInspector.inspectWindow(
                  root = root,
                  packageName = pkg ?: "afree",
                  screenWidth = screenW,
                  screenHeight = screenH
                )
              } finally {
                @Suppress("DEPRECATION")
                runCatching { root.recycle() }
              }

            val isNewVideo = inspection.videoSignature != lastProcessedSignature
            if (isNewVideo) {
              lastProcessedSignature = inspection.videoSignature
              processNewVideo(inspection, settings, screenW, screenH)
            } else {
              // Video did not change yet; retry scroll if autoScroll is enabled
              if (settings.autoScrollEnabled) {
                performScrollStep(settings.scrollSpeed, screenW, screenH, inspection)
              } else {
                AutomationCoordinator.updateState {
                  it.copy(
                    phase = AutomationPhase.WATCHING,
                    currentVideoLabel = inspection.displayLabel,
                    lastActionNote = "Auto Scroll désactivé — en attente d'une nouvelle vidéo."
                  )
                }
                delay(1200L)
              }
            }
          }
        } catch (_: CancellationException) {
          // Normal cancellation when STOP is requested
        } catch (e: Exception) {
          automationRepository.logAction(
            actionType = ActionType.ERROR,
            detectionMethod = DetectionMethod.SYSTEM,
            videoSignature = lastProcessedSignature ?: "error",
            videoLabel = "Erreur de détection",
            details = e.localizedMessage ?: "Interruption de sécurité"
          )
          AutomationCoordinator.requestStop("Pause de sécurité suite à une erreur.")
        } finally {
          dismissTransparentNotification()
        }
      }
  }

  private suspend fun processNewVideo(
    inspection: WindowInspectionResult,
    settings: AutomationSettings,
    screenW: Int,
    screenH: Int
  ) {
    val existingRecord = automationRepository.findProcessedVideo(inspection.videoSignature)
    val alreadyProcessedAndLiked =
      existingRecord?.wasLikedByAssistant == true ||
        existingRecord?.wasAlreadyLiked == true ||
        inspection.videoSignature in sessionLikedSignatures

    AutomationCoordinator.updateState {
      it.copy(
        isTargetAppActive = true,
        phase = AutomationPhase.WATCHING,
        currentVideoLabel = inspection.displayLabel,
        totalWatchSeconds = settings.watchDurationSeconds,
        secondsRemaining = settings.watchDurationSeconds,
        lastActionNote = "Nouvelle vidéo détectée : ${inspection.displayLabel}"
      )
    }
    postTransparentNotification("Visionnage : ${inspection.displayLabel}")

    automationRepository.logAction(
      actionType = ActionType.NEW_VIDEO,
      detectionMethod = DetectionMethod.ACCESSIBILITY,
      videoSignature = inspection.videoSignature,
      videoLabel = inspection.displayLabel,
      details = if (alreadyProcessedAndLiked) "Vidéo déjà enregistrée" else "Nouveau contenu détecté"
    )

    // Watch phase: count down smoothly while staying responsive to STOP
    val totalSec = settings.watchDurationSeconds.coerceIn(2, 30)
    val preLikeWatchSec = (totalSec / 2).coerceAtLeast(1)
    for (sec in totalSec downTo (totalSec - preLikeWatchSec + 1)) {
      if (!AutomationCoordinator.liveStatus.value.isRunning) return
      AutomationCoordinator.updateState { it.copy(secondsRemaining = sec) }
      delay(1000L)
    }

    // Auto Like phase
    if (settings.autoLikeEnabled && AutomationCoordinator.liveStatus.value.isRunning) {
      handleAutoLike(inspection, settings, alreadyProcessedAndLiked)
    } else if (alreadyProcessedAndLiked) {
      automationRepository.logAction(
        actionType = ActionType.DUPLICATE_SKIPPED,
        detectionMethod = DetectionMethod.DEDUP_CACHE,
        videoSignature = inspection.videoSignature,
        videoLabel = inspection.displayLabel,
        details = "Déjà traitée précédemment (anti-doublon)"
      )
    }

    // Remaining watch time before scrolling
    val remainingSec = (totalSec - preLikeWatchSec).coerceAtLeast(1)
    for (sec in remainingSec downTo 1) {
      if (!AutomationCoordinator.liveStatus.value.isRunning) return
      AutomationCoordinator.updateState {
        it.copy(phase = AutomationPhase.WATCHING, secondsRemaining = sec)
      }
      delay(1000L)
    }

    // Auto Scroll phase
    if (settings.autoScrollEnabled && AutomationCoordinator.liveStatus.value.isRunning) {
      performScrollStep(settings.scrollSpeed, screenW, screenH, inspection)
    } else {
      AutomationCoordinator.updateState {
        it.copy(
          secondsRemaining = 0,
          lastActionNote = "Vidéo terminée (Auto Scroll désactivé)."
        )
      }
    }
  }

  private suspend fun handleAutoLike(
    inspection: WindowInspectionResult,
    settings: AutomationSettings,
    alreadyInCache: Boolean
  ) {
    if (alreadyInCache) {
      AutomationCoordinator.updateState {
        it.copy(
          phase = AutomationPhase.ANALYZING_LIKE,
          lastActionNote = "Vidéo déjà traitée — aucun double Like."
        )
      }
      automationRepository.logAction(
        actionType = ActionType.DUPLICATE_SKIPPED,
        detectionMethod = DetectionMethod.DEDUP_CACHE,
        videoSignature = inspection.videoSignature,
        videoLabel = inspection.displayLabel,
        details = "Signature déjà présente dans le cache local"
      )
      return
    }

    val candidate = inspection.likeCandidate
    if (candidate == null) {
      AutomationCoordinator.updateState {
        it.copy(
          phase = AutomationPhase.ANALYZING_LIKE,
          lastActionNote = "Bouton Like non détecté sur cet écran."
        )
      }
      automationRepository.markVideoProcessed(
        signature = inspection.videoSignature,
        label = inspection.displayLabel,
        wasLikedByAssistant = false,
        wasAlreadyLiked = false
      )
      return
    }

    AutomationCoordinator.updateState {
      it.copy(
        phase = AutomationPhase.ANALYZING_LIKE,
        lastActionNote = "Vérification de l'état du Like…"
      )
    }

    // Tier 1: Accessibility node explicit flags
    if (candidate.explicitState == ExplicitLikeState.LIKED) {
      sessionLikedSignatures.add(inspection.videoSignature)
      automationRepository.markVideoProcessed(
        signature = inspection.videoSignature,
        label = inspection.displayLabel,
        wasLikedByAssistant = false,
        wasAlreadyLiked = true
      )
      automationRepository.logAction(
        actionType = ActionType.ALREADY_LIKED,
        detectionMethod = DetectionMethod.ACCESSIBILITY,
        videoSignature = inspection.videoSignature,
        videoLabel = inspection.displayLabel,
        details = "État sélectionné détecté via l'arbre d'accessibilité"
      )
      AutomationCoordinator.updateState {
        it.copy(lastActionNote = "Déjà likée (accessibilité) — ignorée.")
      }
      return
    }

    // Tier 2: Visual recognition (Android 11+ / API 30+)
    if (settings.visualRecognitionEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val visualResult = captureAndAnalyzeLikeRegion(candidate.bounds)
      if (visualResult != null && visualResult.isAlreadyLiked) {
        sessionLikedSignatures.add(inspection.videoSignature)
        automationRepository.markVideoProcessed(
          signature = inspection.videoSignature,
          label = inspection.displayLabel,
          wasLikedByAssistant = false,
          wasAlreadyLiked = true
        )
        val pct = (visualResult.warmPixelRatio * 100f).toInt()
        automationRepository.logAction(
          actionType = ActionType.ALREADY_LIKED,
          detectionMethod = DetectionMethod.VISUAL_RECOGNITION,
          videoSignature = inspection.videoSignature,
          videoLabel = inspection.displayLabel,
          details = "Cœur actif détecté visuellement ($pct% pixels chauds)"
        )
        AutomationCoordinator.updateState {
          it.copy(lastActionNote = "Déjà likée (reconnaissance visuelle) — ignorée.")
        }
        return
      }
    }

    // Platform rate-limit cooldown between likes (>= 1800 ms)
    val elapsedSinceLastLike = System.currentTimeMillis() - lastLikeActionAtMs
    if (elapsedSinceLastLike < 1800L) {
      delay(1800L - elapsedSinceLastLike)
    }
    if (!AutomationCoordinator.liveStatus.value.isRunning) return

    val clicked = performLikeClick(candidate)
    if (clicked) {
      lastLikeActionAtMs = System.currentTimeMillis()
      consecutiveFailures = 0
      sessionLikedSignatures.add(inspection.videoSignature)
      automationRepository.markVideoProcessed(
        signature = inspection.videoSignature,
        label = inspection.displayLabel,
        wasLikedByAssistant = true,
        wasAlreadyLiked = false
      )
      val method =
        if (settings.visualRecognitionEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          DetectionMethod.VISUAL_RECOGNITION
        } else {
          DetectionMethod.ACCESSIBILITY
        }
      automationRepository.logAction(
        actionType = ActionType.LIKED,
        detectionMethod = method,
        videoSignature = inspection.videoSignature,
        videoLabel = inspection.displayLabel,
        details = "Like effectué automatiquement"
      )
      AutomationCoordinator.updateState {
        it.copy(lastActionNote = "Like effectué sur ${inspection.displayLabel}")
      }
      postTransparentNotification("Like effectué • ${inspection.displayLabel}")
    } else {
      consecutiveFailures++
      automationRepository.logAction(
        actionType = ActionType.ERROR,
        detectionMethod = DetectionMethod.ACCESSIBILITY,
        videoSignature = inspection.videoSignature,
        videoLabel = inspection.displayLabel,
        details = "Impossible d'activer le bouton Like"
      )
      if (consecutiveFailures >= 5) {
        AutomationCoordinator.updateState {
          it.copy(phase = AutomationPhase.RATE_LIMITED)
        }
        AutomationCoordinator.requestStop("Pause automatique après plusieurs échecs consécutifs.")
      }
    }
  }

  private suspend fun performLikeClick(candidate: LikeNodeCandidate): Boolean {
    val nodeClicked =
      candidate.clickableNode?.let { node ->
        runCatching { node.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrDefault(false)
      } ?: false

    if (nodeClicked) return true

    // Fallback: single natural tap gesture at node center
    val cx = candidate.bounds.centerX().toFloat()
    val cy = candidate.bounds.centerY().toFloat()
    if (cx <= 0f || cy <= 0f) return false

    val path = Path().apply { moveTo(cx, cy) }
    val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()
    return dispatchGestureSuspend(gesture)
  }

  private suspend fun performScrollStep(
    speed: ScrollSpeed,
    screenW: Int,
    screenH: Int,
    inspection: WindowInspectionResult
  ) {
    AutomationCoordinator.updateState {
      it.copy(
        phase = AutomationPhase.SCROLLING,
        secondsRemaining = 0,
        lastActionNote = "Défilement (${speed.labelFr}) vers la vidéo suivante…"
      )
    }

    val x = (screenW * 0.50f)
    val startY = (screenH * 0.78f)
    val endY = (screenH * 0.22f)
    val path =
      Path().apply {
        moveTo(x, startY)
        lineTo(x, endY)
      }
    val stroke = GestureDescription.StrokeDescription(path, 0L, speed.swipeDurationMs)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()

    val scrolled = dispatchGestureSuspend(gesture)
    if (scrolled) {
      consecutiveFailures = 0
      automationRepository.logAction(
        actionType = ActionType.SCROLLED,
        detectionMethod = DetectionMethod.GESTURE,
        videoSignature = inspection.videoSignature,
        videoLabel = inspection.displayLabel,
        details = "Vitesse ${speed.labelFr} (${speed.swipeDurationMs} ms)"
      )
    } else {
      consecutiveFailures++
      if (consecutiveFailures >= 5) {
        AutomationCoordinator.requestStop("Gestes bloqués par le système — arrêt de sécurité.")
        return
      }
    }
    delay(speed.postScrollSettleMs)
  }

  private suspend fun dispatchGestureSuspend(gesture: GestureDescription): Boolean =
    suspendCancellableCoroutine { cont ->
      val accepted =
        dispatchGesture(
          gesture,
          object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(false)
            }
          },
          null
        )
      if (!accepted && cont.isActive) {
        cont.resume(false)
      }
    }

  private suspend fun captureAndAnalyzeLikeRegion(bounds: Rect): com.example.automation.VisualLikeResult? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    return suspendCancellableCoroutine { cont ->
      try {
        takeScreenshot(
          Display.DEFAULT_DISPLAY,
          mainExecutor,
          object : TakeScreenshotCallback {
            override fun onSuccess(screenshot: ScreenshotResult) {
              var hardwareBitmap: Bitmap? = null
              var softwareBitmap: Bitmap? = null
              try {
                hardwareBitmap =
                  Bitmap.wrapHardwareBuffer(screenshot.hardwareBuffer, screenshot.colorSpace)
                softwareBitmap = hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                val result =
                  softwareBitmap?.let { VisualLikeAnalyzer.analyzeBitmapRegion(it, bounds) }
                if (cont.isActive) cont.resume(result)
              } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
              } finally {
                softwareBitmap?.recycle()
                hardwareBitmap?.recycle()
                runCatching { screenshot.hardwareBuffer.close() }
              }
            }

            override fun onFailure(errorCode: Int) {
              if (cont.isActive) cont.resume(null)
            }
          }
        )
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

  private fun stopAutomationLoop(logStop: Boolean) {
    automationLoopJob?.cancel()
    automationLoopJob = null
    dismissTransparentNotification()
    if (logStop) {
      serviceScope.launch {
        automationRepository.logAction(
          actionType = ActionType.STOPPED,
          detectionMethod = DetectionMethod.SYSTEM,
          videoSignature = lastProcessedSignature ?: "session",
          videoLabel = "Assistant Afree Auto Like",
          details = "Session arrêtée"
        )
      }
    }
  }

  private fun getScreenDimensions(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
      val b = wm.currentWindowMetrics.bounds
      Pair(b.width().coerceAtLeast(720), b.height().coerceAtLeast(1280))
    } else {
      val dm = resources.displayMetrics
      Pair(dm.widthPixels.coerceAtLeast(720), dm.heightPixels.coerceAtLeast(1280))
    }
  }

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
          )
          .apply { description = getString(R.string.notif_channel_desc) }
      manager.createNotificationChannel(channel)
    }
  }

  private fun postTransparentNotification(statusText: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
    val stopIntent =
      PendingIntent.getBroadcast(
        this,
        1,
        Intent(this, AutomationStopReceiver::class.java).apply {
          action = AutomationStopReceiver.ACTION_STOP_AUTOMATION
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

    val notification =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(getString(R.string.notif_title_active))
        .setContentText(statusText)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setContentIntent(openIntent)
        .addAction(0, getString(R.string.notif_action_stop), stopIntent)
        .build()

    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(NOTIFICATION_ID, notification)
  }

  private fun dismissTransparentNotification() {
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.cancel(NOTIFICATION_ID)
  }

  companion object {
    private const val CHANNEL_ID = "afree_automation_channel"
    private const val NOTIFICATION_ID = 4041
  }
}
