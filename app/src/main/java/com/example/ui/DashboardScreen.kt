package com.example.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.automation.AutomationPhase
import com.example.data.local.ActionLogEntity
import com.example.data.local.ActionType
import com.example.service.AccessibilityHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
  uiState: AfreeUiState,
  onRequestStart: () -> Unit,
  onStop: () -> Unit,
  onAcceptConsent: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.FRANCE) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // 1. Hero Telemetry Card
      item {
        HeroStatusCard(
          uiState = uiState,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings
        )
      }

      // 2. Explicit Consent & Accessibility Readiness Gate
      if (!uiState.settings.userConsentAccepted || !uiState.isSystemAccessibilityEnabled) {
        item {
          ReadinessSetupCard(
            consentAccepted = uiState.settings.userConsentAccepted,
            accessibilityEnabled = uiState.isSystemAccessibilityEnabled,
            onAcceptConsent = onAcceptConsent,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings
          )
        }
      }

      // 3. Primary Control Buttons (START / STOP / Open Afree)
      item {
        ControlDeckCard(
          uiState = uiState,
          onStart = onRequestStart,
          onStop = onStop,
          onLaunchAfree = { launchAfreeOrNotify(context, uiState.settings.targetPackageFilter) }
        )
      }

      // 4. Counters Grid (3 KPI cards)
      item {
        TelemetryCountersRow(
          videosWatched = uiState.videosWatchedCount,
          likesPerformed = uiState.likesPerformedCount,
          alreadyLiked = uiState.alreadyLikedCount
        )
      }

      // 5. History Section Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Text(
              text = "Historique des actions",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground
            )
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceVariant
            ) {
              Text(
                text = uiState.actionLogs.size.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
              )
            }
          }

          if (uiState.actionLogs.isNotEmpty()) {
            TextButton(
              onClick = onClearHistory,
              modifier = Modifier.testTag("clear_history_button").minimumInteractiveComponentSize()
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Effacer l'historique",
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(text = "Effacer")
            }
          }
        }
      }

      // 6. Action History Items or Empty State
      if (uiState.actionLogs.isEmpty()) {
        item {
          EmptyHistoryCard()
        }
      } else {
        items(items = uiState.actionLogs, key = { it.id }) { log ->
          ActionLogRow(log = log, timeFormatter = timeFormatter)
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun HeroStatusCard(
  uiState: AfreeUiState,
  onOpenAccessibilitySettings: () -> Unit
) {
  val live = uiState.liveStatus
  val statusColor by
    animateColorAsState(
      targetValue =
        if (live.isRunning) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      animationSpec = tween(260),
      label = "status_color"
    )

  Card(
    shape = MaterialTheme.shapes.large,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (live.isRunning) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
      ),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_assistant),
        contentDescription = "Bannière visuelle Afree Auto Like",
        contentScale = ContentScale.Crop,
        alpha = 0.30f,
        modifier = Modifier.matchParentSize()
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                  )
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = CircleShape,
            color =
              if (live.isRunning) MaterialTheme.colorScheme.secondaryContainer
              else MaterialTheme.colorScheme.surfaceVariant
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier =
                  Modifier.size(8.dp).clip(CircleShape).background(statusColor)
              )
              Text(
                text = if (live.isRunning) "ACTIF" else "EN PAUSE",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color =
                  if (live.isRunning) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          Surface(
            onClick = onOpenAccessibilitySettings,
            shape = CircleShape,
            color =
              if (uiState.isSystemAccessibilityEnabled)
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
              else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            modifier = Modifier.testTag("accessibility_pill")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector =
                  if (uiState.isSystemAccessibilityEnabled) Icons.Rounded.CheckCircle
                  else Icons.Rounded.AccessibilityNew,
                contentDescription = "Statut du service d'accessibilité",
                modifier = Modifier.size(15.dp),
                tint =
                  if (uiState.isSystemAccessibilityEnabled)
                    MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onPrimaryContainer
              )
              Text(
                text =
                  if (uiState.isSystemAccessibilityEnabled) "Accessibilité prête"
                  else "Accessibilité requise",
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (uiState.isSystemAccessibilityEnabled)
                    MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onPrimaryContainer
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = live.phase.labelFr,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = live.lastActionNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }

        AnimatedVisibility(visible = live.isRunning && live.phase == AutomationPhase.WATCHING) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = live.currentVideoLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
              )
              Text(
                text = "${live.secondsRemaining}s / ${live.totalWatchSeconds}s",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
              )
            }
            val progress =
              if (live.totalWatchSeconds > 0) {
                ((live.totalWatchSeconds - live.secondsRemaining).toFloat() /
                    live.totalWatchSeconds.toFloat())
                  .coerceIn(0f, 1f)
              } else {
                0f
              }
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
              color = MaterialTheme.colorScheme.secondary,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReadinessSetupCard(
  consentAccepted: Boolean,
  accessibilityEnabled: Boolean,
  onAcceptConsent: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.tertiary
        )
        Text(
          text = "Autorisation explicite & configuration",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Text(
        text =
          "L'automatisation fonctionne uniquement avec votre accord explicite, de manière transparente (notification visible) et sans contourner les limites d'Afree.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (!consentAccepted) {
        Button(
          onClick = onAcceptConsent,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("accept_consent_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("J'autorise l'automatisation")
        }
      }

      if (!accessibilityEnabled) {
        FilledTonalButton(
          onClick = onOpenAccessibilitySettings,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("enable_accessibility_button")
        ) {
          Icon(
            imageVector = Icons.Rounded.AccessibilityNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Activer le service d'accessibilité")
        }
      }
    }
  }
}

@Composable
private fun ControlDeckCard(
  uiState: AfreeUiState,
  onStart: () -> Unit,
  onStop: () -> Unit,
  onLaunchAfree: () -> Unit
) {
  val canStart =
    uiState.settings.userConsentAccepted &&
      uiState.isSystemAccessibilityEnabled &&
      !uiState.liveStatus.isRunning
  val isRunning = uiState.liveStatus.isRunning

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Button(
          onClick = onStart,
          enabled = canStart,
          modifier =
            Modifier.weight(1f)
              .height(54.dp)
              .minimumInteractiveComponentSize()
              .testTag("start_button"),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Démarrer l'automatisation"
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = "START", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onStop,
          enabled = isRunning,
          modifier =
            Modifier.weight(1f)
              .height(54.dp)
              .minimumInteractiveComponentSize()
              .testTag("stop_button"),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
          Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = "Arrêter l'automatisation"
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = "STOP", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        val activeSummary = buildString {
          append(if (uiState.settings.autoScrollEnabled) "Scroll: ON" else "Scroll: OFF")
          append(" • ")
          append(if (uiState.settings.autoLikeEnabled) "Like: ON" else "Like: OFF")
          append(" • ")
          append("${uiState.settings.watchDurationSeconds}s")
        }
        Text(
          text = activeSummary,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedButton(
          onClick = onLaunchAfree,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("open_afree_button"),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(text = "Ouvrir Afree", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Ouvrir l'application Afree",
            modifier = Modifier.size(16.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun TelemetryCountersRow(
  videosWatched: Int,
  likesPerformed: Int,
  alreadyLiked: Int
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    CounterMetricCard(
      label = "Vidéos\nregardées",
      value = videosWatched,
      icon = Icons.Rounded.RemoveRedEye,
      accentColor = MaterialTheme.colorScheme.secondary,
      testTag = "counter_watched",
      modifier = Modifier.weight(1f)
    )
    CounterMetricCard(
      label = "Likes\neffectués",
      value = likesPerformed,
      icon = Icons.Rounded.Favorite,
      accentColor = MaterialTheme.colorScheme.primary,
      testTag = "counter_likes",
      modifier = Modifier.weight(1f)
    )
    CounterMetricCard(
      label = "Déjà\nlikées",
      value = alreadyLiked,
      icon = Icons.Rounded.FavoriteBorder,
      accentColor = MaterialTheme.colorScheme.tertiary,
      testTag = "counter_already_liked",
      modifier = Modifier.weight(1f)
    )
  }
}

@Composable
private fun CounterMetricCard(
  label: String,
  value: Int,
  icon: ImageVector,
  accentColor: Color,
  testTag: String,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.testTag(testTag),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp)
        )
      }
      Text(
        text = value.toString(),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        minLines = 2
      )
    }
  }
}

@Composable
private fun ActionLogRow(log: ActionLogEntity, timeFormatter: SimpleDateFormat) {
  val (icon, tint) =
    when (log.actionType) {
      ActionType.LIKED -> Icons.Rounded.Favorite to MaterialTheme.colorScheme.primary
      ActionType.ALREADY_LIKED -> Icons.Rounded.FavoriteBorder to MaterialTheme.colorScheme.tertiary
      ActionType.DUPLICATE_SKIPPED -> Icons.Rounded.Shield to MaterialTheme.colorScheme.tertiary
      ActionType.SCROLLED -> Icons.Rounded.SwipeUp to MaterialTheme.colorScheme.secondary
      ActionType.NEW_VIDEO -> Icons.Rounded.Visibility to MaterialTheme.colorScheme.onSurface
      ActionType.STARTED -> Icons.Rounded.PlayArrow to MaterialTheme.colorScheme.secondary
      ActionType.STOPPED -> Icons.Rounded.PauseCircle to MaterialTheme.colorScheme.onSurfaceVariant
      ActionType.ERROR -> Icons.Rounded.WarningAmber to MaterialTheme.colorScheme.primary
    }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = log.actionType.labelFr,
          tint = tint,
          modifier = Modifier.size(20.dp)
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = log.actionType.labelFr,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          Text(
            text = timeFormatter.format(Date(log.timestamp)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Text(
          text = log.videoLabel,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
          ) {
            Text(
              text = log.detectionMethod.labelFr,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
          if (log.details.isNotBlank()) {
            Text(
              text = log.details,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyHistoryCard() {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp)
      )
      Text(
        text = "Aucune action enregistrée",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text =
          "Activez l'accessibilité, appuyez sur START puis ouvrez Afree pour suivre les vidéos regardées, les Likes et les doublons évités en temps réel.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

private fun launchAfreeOrNotify(context: Context, filter: String) {
  val launched = AccessibilityHelper.tryLaunchAfreeApp(context, filter)
  if (!launched) {
    Toast.makeText(
        context,
        "Afree introuvable automatiquement. Ouvrez-la manuellement ou vérifiez son nom de package dans Paramètres.",
        Toast.LENGTH_LONG
      )
      .show()
  }
}
