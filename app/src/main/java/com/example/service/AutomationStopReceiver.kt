package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.automation.AutomationCoordinator

class AutomationStopReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action == ACTION_STOP_AUTOMATION) {
      AutomationCoordinator.requestStop("Arrêt demandé depuis la notification.")
    }
  }

  companion object {
    const val ACTION_STOP_AUTOMATION = "com.example.ACTION_STOP_AUTOMATION"
  }
}
