package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import com.example.ui.PasargadWalletAppScreen
import com.example.ui.WalletViewModel
import com.example.ui.theme.PasargadWalletTheme

class MainActivity : ComponentActivity() {

  private val viewModel: WalletViewModel by viewModels {
    val app = application as PasargadWalletApp
    WalletViewModel.Factory(app.repository)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    refreshPermissions()

    setContent {
      val smsPermissionLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
          val readGranted =
            results[Manifest.permission.READ_SMS] ?: hasPermission(Manifest.permission.READ_SMS)
          val receiveGranted =
            results[Manifest.permission.RECEIVE_SMS] ?: hasPermission(Manifest.permission.RECEIVE_SMS)
          viewModel.updatePermissionStatus(readGranted, receiveGranted)
          if (readGranted) {
            viewModel.syncInbox()
          }
        }

      LaunchedEffect(Unit) {
        refreshPermissions()
      }

      PasargadWalletTheme {
        PasargadWalletAppScreen(
          viewModel = viewModel,
          onRequestSmsPermission = {
            smsPermissionLauncher.launch(
              arrayOf(
                Manifest.permission.READ_SMS,
                Manifest.permission.RECEIVE_SMS,
              )
            )
          },
          onOpenAppSettings = {
            val intent =
              Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
              )
            startActivity(intent)
          },
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    refreshPermissions()
  }

  private fun refreshPermissions() {
    viewModel.updatePermissionStatus(
      hasReadSms = hasPermission(Manifest.permission.READ_SMS),
      hasReceiveSms = hasPermission(Manifest.permission.RECEIVE_SMS),
    )
  }

  private fun hasPermission(permission: String): Boolean {
    return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
  }
}
