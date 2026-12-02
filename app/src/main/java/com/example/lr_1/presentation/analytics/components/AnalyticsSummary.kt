package com.example.lr_1.presentation.analytics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.presentation.analytics.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun AnalyticsSummary(state: SensorAnalyticsState) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryMetric("Записи", state.records.size.toString(), Modifier.weight(1f))
        SummaryMetric(
            "Актуатор",
            state.records.count(SensorReading::actionTriggered).toString(),
            Modifier.weight(1f),
        )
        SummaryMetric(
            "Інтервал",
            "${state.recordingIntervalMs} мс",
            Modifier.weight(1f),
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AnalyticsSummaryPreview() {
    LR_1Theme { AnalyticsSummary(SensorAnalyticsState()) }
}
