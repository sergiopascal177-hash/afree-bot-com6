package com.example.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScrollSpeed
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  uiState: AfreeUiState,
  onSetAutoScroll: (Boolean) -> Unit,
  onSetAutoLike: (Boolean) -> Unit,
  onSetVisualRecognition: (Boolean) -> Unit,
  onSetWatchDuration: (Int) -> Unit,
  onSetScrollSpeed: (ScrollSpeed) -> Unit,
  onSetTargetPackageFilter: (String) -> Unit,
  onSetUserConsent: (Boolean) -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onResetAllData: () -> Unit,
  modifier: Modifier = Modifier
) {
  val settings = uiState.settings
  var packageDraft by remember(settings.targetPackageFilter) {
    mutableStateOf(settings.targetPackageFilter)
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // 1. Modules d'automatisation
      item {
        SettingsSectionCard(title = "Modules d'automatisation") {
          ToggleSettingRow(
            icon = Icons.Rounded.SwipeUp,
            title = "Activer Auto Scroll",
            subtitle = "Fait défiler automatiquement vers la vidéo suivante après visionnage.",
            checked = settings.autoScrollEnabled,
            onCheckedChange = onSetAutoScroll,
            testTag = "switch_auto_scroll"
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          ToggleSettingRow(
            icon = Icons.Rounded.Favorite,
            title = "Activer Auto Like",
            subtitle = "Clique sur Like uniquement si la vidéo n'est pas déjà likée.",
            checked = settings.autoLikeEnabled,
            onCheckedChange = onSetAutoLike,
            testTag = "switch_auto_like"
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          val supportsVisual = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
          ToggleSettingRow(
            icon = Icons.Rounded.RemoveRedEye,
            title = "Reconnaissance visuelle",
            subtitle =
              if (supportsVisual) {
                "Analyse la couleur du bouton Like par capture locale (Android 11+)."
              } else {
                "Disponible à partir d'Android 11 (Android 10 utilise l'arbre d'accessibilité)."
              },
            checked = settings.visualRecognitionEnabled && supportsVisual,
            enabled = supportsVisual,
            onCheckedChange = onSetVisualRecognition,
            testTag = "switch_visual_recognition"
          )
        }
      }

      // 2. Rythme & Vitesse
      item {
        SettingsSectionCard(title = "Durée et vitesse") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
              )
              Text(
                text = "Durée de visionnage",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Text(
              text = "${settings.watchDurationSeconds} sec",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.secondary
            )
          }

          Slider(
            value = settings.watchDurationSeconds.toFloat(),
            onValueChange = { onSetWatchDuration(it.roundToInt()) },
            valueRange = 2f..30f,
            steps = 27,
            modifier = Modifier.fillMaxWidth().testTag("watch_duration_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.secondary,
                activeTrackColor = MaterialTheme.colorScheme.secondary
              )
          )

          Text(
            text = "Temps d'observation avant le scroll automatique (2 à 30 secondes).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Speed,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Text(
              text = "Vitesse du scroll",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val speeds = ScrollSpeed.entries
            speeds.forEachIndexed { index, speed ->
              SegmentedButton(
                selected = settings.scrollSpeed == speed,
                onClick = { onSetScrollSpeed(speed) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = speeds.size),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("speed_${speed.name.lowercase()}")
              ) {
                Text(text = speed.labelFr)
              }
            }
          }

          Text(
            text =
              "Lent (${ScrollSpeed.LENT.swipeDurationMs} ms) • Normal (${ScrollSpeed.NORMAL.swipeDurationMs} ms) • Rapide (${ScrollSpeed.RAPIDE.swipeDurationMs} ms)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // 3. Application cible Afree
      item {
        SettingsSectionCard(title = "Application cible (Afree)") {
          Text(
            text =
              "Indiquez un mot-clé ou le nom de package exact de l'application Afree afin que l'assistant agisse exclusivement dans Afree.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          OutlinedTextField(
            value = packageDraft,
            onValueChange = { packageDraft = it },
            label = { Text("Filtre ou ID de package") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("target_package_input")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            AssistChip(
              onClick = {
                packageDraft = "afree"
                onSetTargetPackageFilter("afree")
              },
              label = { Text("afree") }
            )
            AssistChip(
              onClick = {
                packageDraft = "com.afree.app"
                onSetTargetPackageFilter("com.afree.app")
              },
              label = { Text("com.afree.app") }
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
              onClick = { onSetTargetPackageFilter(packageDraft) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("save_package_button")
            ) {
              Text("Appliquer")
            }
          }
        }
      }

      // 4. Autorisation & Données locales
      item {
        SettingsSectionCard(title = "Autorisation & Données locales") {
          ToggleSettingRow(
            icon = Icons.Rounded.Shield,
            title = "Autorisation explicite",
            subtitle =
              "Requis pour exécuter les gestes et détecter les boutons Like sur votre appareil.",
            checked = settings.userConsentAccepted,
            onCheckedChange = onSetUserConsent,
            testTag = "switch_user_consent"
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            FilledTonalButton(
              onClick = onOpenAccessibilitySettings,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("settings_accessibility_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.AccessibilityNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Accessibilité")
            }

            OutlinedButton(
              onClick = onResetAllData,
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("reset_all_data_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Réinitialiser")
            }
          }

          Text(
            text = "Vidéos uniques mémorisées (anti-doublon) : ${uiState.uniqueProcessedCount}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // 5. Compatibilité & Compilation APK
      item {
        SettingsSectionCard(title = "Compatibilité Android 10–15 & APK") {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary
            )
            Text(
              text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) détecté",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Text(
            text =
              "• Compatible Android 10 (API 29) à Android 15+ (API 35/36).\n" +
                "• Aucune collecte de données, aucune dissimulation, arrêt instantané via STOP ou la notification.\n" +
                "• Pour compiler l'APK installable dans Android Studio : Build > Build Bundle(s) / APK(s) > Build APK(s), ou exécutez ./gradlew assembleDebug.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Build,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "APK généré dans app/build/outputs/apk/debug/",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
      content()
    }
  }
}

@Composable
private fun ToggleSettingRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  enabled: Boolean = true
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint =
        if (checked && enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      modifier = Modifier.testTag(testTag)
    )
  }
}
