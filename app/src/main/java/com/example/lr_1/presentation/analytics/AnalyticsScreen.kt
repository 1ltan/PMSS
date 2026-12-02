package com.example.lr_1.presentation.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lr_1.presentation.analytics.components.*

@Composable
fun AnalyticsScreen(viewModel: SensorViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AnalyticsContent(state = state, onAction = viewModel::onAction)
}
