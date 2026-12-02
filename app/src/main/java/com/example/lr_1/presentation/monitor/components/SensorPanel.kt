package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.domain.Acceleration
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun SensorPanel(state: SmartBlindState) {
    Panel("Сенсор", sensorStatusText(state.sensorStatus)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("X", number(state.raw?.x), "м/с²", Modifier.weight(1f))
            MetricCard("Y", number(state.raw?.y), "м/с²", Modifier.weight(1f))
            MetricCard("Z", number(state.raw?.z), "м/с²", Modifier.weight(1f))
        }
        Text(
            "Оброблено подій: ${state.samples}. Нахил пристрою імітує кут світла.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.invalidReading) {
            ErrorNotice("Некоректний вектор. Останній валідний стан жалюзі збережено.")
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun SensorPanelPreview() {
    LR_1Theme { SensorPanel(SmartBlindState(raw = Acceleration(1f, 3f, 9f))) }
}
