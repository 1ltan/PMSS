package com.example.lr_1.presentation.analytics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.lr_1.domain.BlindStateClass
import com.example.lr_1.presentation.analytics.*
import com.example.lr_1.presentation.theme.LR_1Theme
import java.util.Locale

@Composable
internal fun ModelPanel(state: SensorAnalyticsState) {
    AnalyticsPanel("AI Insights", "TensorFlow Lite · inference на пристрої") {
        val prediction = state.prediction
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(
                    prediction?.state?.label ?: "Накопичення вікна",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (prediction?.state == BlindStateClass.ANOMALY) {
                        AnalyticsDanger
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    prediction?.let {
                        "Confidence ${String.format(Locale.US, "%.1f", it.confidence * 100)} %"
                    } ?: "${state.windowSamples}/20 вимірів",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ModelBadge(ready = state.modelReady, failed = state.modelError != null)
        }
        LinearProgressIndicator(
            progress = {
                prediction?.confidence ?: (state.windowSamples / 20f).coerceIn(0f, 1f)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        prediction?.let { current ->
            Text("Розподіл імовірностей", style = MaterialTheme.typography.titleMedium)
            BlindStateClass.entries.zip(current.probabilities).forEach { (blindState, probability) ->
                ProbabilityRow(blindState.label, probability)
            }
        }
        if (state.anomalyDetected) {
            Notice("Виявлено аномалію сенсора.", AnalyticsDanger)
        }
        state.modelError?.let { Notice(it, AnalyticsDanger) }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ModelPanelPreview() {
    LR_1Theme { ModelPanel(SensorAnalyticsState(windowSamples = 12)) }
}
