package com.example

import android.app.Application
import com.example.data.AutomationRepository
import com.example.data.local.AfreeDatabase
import com.example.data.local.SettingsRepository

class AppContainer(application: Application) {
  private val database: AfreeDatabase = AfreeDatabase.build(application)
  val settingsRepository: SettingsRepository = SettingsRepository(application)
  val automationRepository: AutomationRepository =
    AutomationRepository(
      actionLogDao = database.actionLogDao(),
      processedVideoDao = database.processedVideoDao()
    )
}

class AfreeAutoLikeApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}
