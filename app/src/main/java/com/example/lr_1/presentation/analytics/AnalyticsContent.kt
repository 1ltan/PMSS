package com.example.lr_1.presentation.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.analytics.components.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
fun AnalyticsContent(state: SensorAnalyticsState, onAction: (AnalyticsAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text("Локальна аналітика", style = MaterialTheme.typography.headlineLarge)
            Text(
                "ML-стан і часовий ряд без хмарних обчислень",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnalyticsSummary(state)
        ModelPanel(state)
        HistoryPanel(state, onAction)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AnalyticsContentPreview() {
    LR_1Theme { AnalyticsContent(SensorAnalyticsState(), {}) }
}
