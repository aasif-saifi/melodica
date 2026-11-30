package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.navigation.SonoraAppShell
import com.example.ui.theme.SonoraTheme
import com.example.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SonoraApplication

        setContent {
            val context = LocalContext.current
            val musicViewModel: MusicViewModel = viewModel(
                factory = MusicViewModel.Factory(
                    repository = app.repository,
                    playbackController = app.playbackController
                )
            )

            val uiState by musicViewModel.uiState.collectAsStateWithLifecycle()
            val playbackState by musicViewModel.playbackState.collectAsStateWithLifecycle()

            val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

            val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arrayOf(
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }

            fun checkAudioGranted(): Boolean {
                return ContextCompat.checkSelfPermission(
                    context,
                    audioPermission
                ) == PackageManager.PERMISSION_GRANTED
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val audioGranted = results[audioPermission] == true || checkAudioGranted()
                musicViewModel.onPermissionStatusChanged(audioGranted)
            }

            LaunchedEffect(Unit) {
                val granted = checkAudioGranted()
                musicViewModel.onPermissionStatusChanged(granted)
                if (!granted) {
                    permissionLauncher.launch(permissionsToRequest)
                }
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                musicViewModel.onPermissionStatusChanged(checkAudioGranted())
            }

            SonoraTheme(themeMode = uiState.themeMode) {
                SonoraAppShell(
                    viewModel = musicViewModel,
                    uiState = uiState,
                    playbackState = playbackState,
                    onRequestPermission = {
                        permissionLauncher.launch(permissionsToRequest)
                    },
                    onOpenPermissionSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        context.startActivity(intent)
                    }
                )
            }
        }
    }
}
