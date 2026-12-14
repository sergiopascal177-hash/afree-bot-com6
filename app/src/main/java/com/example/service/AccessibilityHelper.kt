package com.example.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils

object AccessibilityHelper {

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expectedComponent = ComponentName(context, AfreeAccessibilityService::class.java)
    val enabledServices =
      Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
      ) ?: return false

    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
      val componentStr = splitter.next()
      val enabledComponent = ComponentName.unflattenFromString(componentStr)
      if (enabledComponent == expectedComponent) {
        return true
      }
    }
    return false
  }

  fun openAccessibilitySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }

  fun matchesTargetPackage(packageName: String?, filter: String): Boolean {
    if (packageName.isNullOrBlank()) return false
    val pkgLower = packageName.lowercase()
    // Never automate our own app or Android system UI
    if (pkgLower == "com.android.systemui" || pkgLower.contains("afreeautolike")) {
      return false
    }
    val tokens =
      filter.split(",", ";", " ")
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return pkgLower.contains("afree")
    return tokens.any { token ->
      if (token.contains('.')) pkgLower == token else pkgLower.contains(token)
    }
  }

  fun tryLaunchAfreeApp(context: Context, configuredFilter: String): Boolean {
    val pm = context.packageManager
    val candidates =
      configuredFilter
        .split(",", ";", " ")
        .map { it.trim() }
        .filter { it.contains('.') } +
        listOf("com.afree.app", "com.afree.video", "com.afree.social", "com.afree")

    for (pkg in candidates.distinct()) {
      val launchIntent = pm.getLaunchIntentForPackage(pkg)
      if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
      }
    }
    return false
  }
}
