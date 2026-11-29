package com.hunter.system

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.hunter.system.ui.SystemApp

class MainActivity : ComponentActivity() {

    private val viewModel: SystemViewModel by viewModels()

    private var askedThisSession = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* Settings screen re-checks on resume */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationsIfNeeded(userInitiated = false)
        setContent {
            SystemApp(
                viewModel = viewModel,
                onRequestNotificationPermission = { requestNotificationsIfNeeded(userInitiated = true) }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDay()
    }

    private fun requestNotificationsIfNeeded(userInitiated: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (userInitiated) openAppNotificationSettings()
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        when {
            granted -> if (userInitiated) openAppNotificationSettings()
            !askedThisSession || userInitiated -> {
                askedThisSession = true
                // If the user has permanently denied, the system dialog won't appear; send them to settings.
                if (userInitiated && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    openAppNotificationSettings()
                } else {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }
}
