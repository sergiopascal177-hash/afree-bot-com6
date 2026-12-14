package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.automation.AutomationCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Afree Auto Like and automation defaults to stopped`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Afree Auto Like", appName)
    assertFalse(AutomationCoordinator.liveStatus.value.isRunning)
  }
}
