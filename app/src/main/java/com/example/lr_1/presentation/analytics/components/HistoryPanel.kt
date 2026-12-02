package com.example.lr_1.presentation.analytics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.presentation.analytics.*
import com.example.lr_1.presentation.theme.LR_1Theme
import java.util.Locale

@Composable
internal fun HistoryPanel(state: SensorAnalyticsState, onAction: (AnalyticsAction) -> Unit) {
    AnalyticsPanel("Динаміка кута", "Room · останні 50 вимірів") {
        if (state.records.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    "Історія порожня. Змініть нахил пристрою або емулятора.",
                    Modifier.fillMaxWidth().padding(18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            SensorLineChart(state.records)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(state.records.first().timestamp), style = MaterialTheme.typography.bodySmall)
                Text("Час", style = MaterialTheme.typography.bodySmall)
                Text(formatTime(state.records.last().timestamp), style = MaterialTheme.typography.bodySmall)
            }
            val values = state.records.map(SensorReading::value)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryMetric(
                    "Мінімум",
                    String.format(Locale.US, "%.1f°", values.min()),
                    Modifier.weight(1f),
                )
                SummaryMetric(
                    "Середнє",
                    String.format(Locale.US, "%.1f°", values.average()),
                    Modifier.weight(1f),
                )
                SummaryMetric(
                    "Максимум",
                    String.format(Locale.US, "%.1f°", values.max()),
                    Modifier.weight(1f),
                )
            }
            Text(
                "Вісь X показує час вимірювання, вісь Y — модельований кут світла.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.databaseError?.let { Notice(it, AnalyticsDanger) }
        OutlinedButton(
            onClick = { onAction(AnalyticsAction.ClearHistory) },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.records.isNotEmpty(),
        ) {
            Text("Очистити локальну історію")
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun HistoryPanelPreview() {
    LR_1Theme { HistoryPanel(SensorAnalyticsState(), {}) }
}
