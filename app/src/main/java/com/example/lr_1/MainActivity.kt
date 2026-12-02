package com.example.lr_1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.lr_1.presentation.analytics.SensorViewModel
import com.example.lr_1.presentation.monitor.SmartBlindAction
import com.example.lr_1.presentation.monitor.SmartBlindScreen
import com.example.lr_1.presentation.monitor.SmartBlindViewModel
import com.example.lr_1.presentation.theme.LR_1Theme
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SmartBlindViewModel by viewModel()
    private val sensorViewModel: SensorViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val analytics = sensorViewModel
        setContent { LR_1Theme { SmartBlindScreen(viewModel, analytics) } }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAction(SmartBlindAction.StartSensor)
    }

    override fun onPause() {
        viewModel.onAction(SmartBlindAction.StopSensor)
        super.onPause()
    }
}
