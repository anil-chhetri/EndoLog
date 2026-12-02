package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.example.notifications.TrackerReminderConstants
import com.example.ui.EndoLogApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

  private var pendingNotificationDestination by mutableStateOf<String?>(null)

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    pendingNotificationDestination = extractDestination(intent)
    window.setFlags(
      WindowManager.LayoutParams.FLAG_SECURE,
      WindowManager.LayoutParams.FLAG_SECURE,
    )
    enableEdgeToEdge()
    setContent {
      val windowSizeClass = calculateWindowSizeClass(this)
      EndoLogApp(
        widthSizeClass = windowSizeClass.widthSizeClass,
        pendingNotificationDestination = pendingNotificationDestination,
        onConsumeNotificationDestination = { pendingNotificationDestination = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractDestination(intent)?.let { destination ->
      pendingNotificationDestination = destination
    }
  }

  private fun extractDestination(intent: Intent?): String? =
    intent?.getStringExtra(TrackerReminderConstants.EXTRA_NAV_DESTINATION)
}
