package com.example.lr_1.presentation.monitor

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lr_1.presentation.analytics.AnalyticsEvent
import com.example.lr_1.presentation.analytics.AnalyticsScreen
import com.example.lr_1.presentation.analytics.SensorViewModel
import com.example.lr_1.presentation.monitor.components.*

@Composable
fun SmartBlindScreen(viewModel: SmartBlindViewModel, sensorViewModel: SensorViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val analyticsState by sensorViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var analyticsVisible by rememberSaveable { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onAction(SmartBlindAction.CameraPermissionResult(granted))
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SmartBlindEvent.ShowMessage ->
                    Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
                SmartBlindEvent.RequestCameraPermission ->
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    LaunchedEffect(sensorViewModel) {
        sensorViewModel.events.collect { event ->
            when (event) {
                is AnalyticsEvent.ShowMessage -> Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            AppHeader(
                state = state,
                analyticsVisible = analyticsVisible,
                onMonitoring = { analyticsVisible = false },
                onAnalytics = { analyticsVisible = true },
            )
            Box(Modifier.weight(1f)) {
                if (analyticsVisible) {
                    AnalyticsScreen(sensorViewModel)
                } else {
                    SmartBlindContent(
                        state = state,
                        analyticsState = analyticsState,
                        onAction = viewModel::onAction,
                    )
                }
            }
        }
    }
}
