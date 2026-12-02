package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.lr_1.presentation.analytics.SensorAnalyticsState
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun RecentReadingsPanel(analyticsState: SensorAnalyticsState) {
    Panel("Останні записи", "П’ять нових вимірів із Room") {
        analyticsState.databaseError?.let { ErrorNotice(it) }
        val latestRecords = analyticsState.records.takeLast(5).asReversed()
        if (latestRecords.isEmpty()) {
            EmptyState("Історія поки порожня")
        } else {
            latestRecords.forEachIndexed { index, record ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(record.stateLabel ?: "Очікування ML", style = MaterialTheme.typography.titleMedium)
                        Text(formatTime(record.timestamp), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "${number(record.value)}°",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (record.actionTriggered) DangerColor else MaterialTheme.colorScheme.primary,
                    )
                }
                if (index != latestRecords.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun RecentReadingsPanelPreview() {
    LR_1Theme { RecentReadingsPanel(SensorAnalyticsState()) }
}
