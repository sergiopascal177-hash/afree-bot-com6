package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.AccessibilityHelper
import com.example.ui.AfreeViewModel
import com.example.ui.DashboardScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.AfreeAutoLikeTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      AfreeAutoLikeTheme {
        AfreeAutoLikeRootApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AfreeAutoLikeRootApp(viewModel: AfreeViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  // Refresh system Accessibility status whenever user returns from Settings
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemAccessibilityStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Request POST_NOTIFICATIONS gracefully on Android 13+ when starting so transparent status notification appears
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.onStartClicked()
    }

  val handleStartRequest: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      viewModel.onStartClicked()
    }
  }

  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val isDashboardSelected =
    currentDestination?.hierarchy?.any { it.route == ROUTE_DASHBOARD } == true
  val isSettingsSelected =
    currentDestination?.hierarchy?.any { it.route == ROUTE_SETTINGS } == true

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = "Afree Auto Like",
              style = MaterialTheme.typography.titleLarge
            )
          },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationBarItem(
              selected = isDashboardSelected,
              onClick = { navigateToTab(ROUTE_DASHBOARD) },
              icon = {
                Icon(
                  imageVector =
                    if (isDashboardSelected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard,
                  contentDescription = "Tableau de bord"
                )
              },
              label = { Text("Tableau de bord") },
              modifier = Modifier.testTag("nav_dashboard")
            )
            NavigationBarItem(
              selected = isSettingsSelected,
              onClick = { navigateToTab(ROUTE_SETTINGS) },
              icon = {
                Icon(
                  imageVector =
                    if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                  contentDescription = "Paramètres"
                )
              },
              label = { Text("Paramètres") },
              modifier = Modifier.testTag("nav_settings")
            )
          }
        }
      }
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationRailItem(
              selected = isDashboardSelected,
              onClick = { navigateToTab(ROUTE_DASHBOARD) },
              icon = {
                Icon(
                  imageVector =
                    if (isDashboardSelected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard,
                  contentDescription = "Tableau de bord"
                )
              },
              label = { Text("Tableau de bord") },
              modifier = Modifier.testTag("rail_dashboard")
            )
            NavigationRailItem(
              selected = isSettingsSelected,
              onClick = { navigateToTab(ROUTE_SETTINGS) },
              icon = {
                Icon(
                  imageVector =
                    if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                  contentDescription = "Paramètres"
                )
              },
              label = { Text("Paramètres") },
              modifier = Modifier.testTag("rail_settings")
            )
          }
        }

        NavHost(
          navController = navController,
          startDestination = ROUTE_DASHBOARD,
          modifier = Modifier.weight(1f).fillMaxSize()
        ) {
          composable(ROUTE_DASHBOARD) {
            DashboardScreen(
              uiState = uiState,
              onRequestStart = handleStartRequest,
              onStop = { viewModel.onStopClicked() },
              onAcceptConsent = { viewModel.setUserConsentAccepted(true) },
              onOpenAccessibilitySettings = {
                AccessibilityHelper.openAccessibilitySettings(context)
              },
              onClearHistory = { viewModel.clearHistory() }
            )
          }
          composable(ROUTE_SETTINGS) {
            SettingsScreen(
              uiState = uiState,
              onSetAutoScroll = { viewModel.setAutoScrollEnabled(it) },
              onSetAutoLike = { viewModel.setAutoLikeEnabled(it) },
              onSetVisualRecognition = { viewModel.setVisualRecognitionEnabled(it) },
              onSetWatchDuration = { viewModel.setWatchDurationSeconds(it) },
              onSetScrollSpeed = { viewModel.setScrollSpeed(it) },
              onSetTargetPackageFilter = { viewModel.setTargetPackageFilter(it) },
              onSetUserConsent = { viewModel.setUserConsentAccepted(it) },
              onOpenAccessibilitySettings = {
                AccessibilityHelper.openAccessibilitySettings(context)
              },
              onResetAllData = { viewModel.resetAllCountersAndCache() }
            )
          }
        }
      }
    }
  }
}
