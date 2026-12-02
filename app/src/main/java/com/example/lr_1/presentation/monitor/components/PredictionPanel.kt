package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.lr_1.presentation.analytics.SensorAnalyticsState
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme
import java.util.Locale

@Composable
internal fun PredictionPanel(analyticsState: SensorAnalyticsState) {
    Panel("AI-аналіз", "Локальна TensorFlow Lite модель") {
        val prediction = analyticsState.prediction
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    prediction?.state?.label ?: "Накопичення даних",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    prediction?.let {
                        "Confidence ${String.format(Locale.US, "%.1f", it.confidence * 100)} %"
                    } ?: "Вікно ${analyticsState.windowSamples}/20",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPill(
                if (analyticsState.modelReady) "ON-DEVICE" else "ОЧІКУВАННЯ",
                if (analyticsState.modelReady) SuccessColor else DangerColor,
            )
        }
        LinearProgressIndicator(
            progress = {
                prediction?.confidence ?: (analyticsState.windowSamples / 20f).coerceIn(0f, 1f)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "${analyticsState.recordingIntervalMs} мс між записами",
            style = MaterialTheme.typography.bodySmall,
        )
        analyticsState.modelError?.let { ErrorNotice(it) }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun PredictionPanelPreview() {
    LR_1Theme { PredictionPanel(SensorAnalyticsState(windowSamples = 12)) }
}
