package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun HeroCard(state: SmartBlindState, openingPercent: Int?) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        "ПОТОЧНИЙ СТАН",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    )
                    Text(blindStateText(openingPercent), style = MaterialTheme.typography.headlineLarge)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${number(state.angle)}°", style = MaterialTheme.typography.headlineLarge)
                    Text("кут світла", style = MaterialTheme.typography.bodySmall)
                }
            }
            BlindsCanvas(openingPercent, state.angle)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroMetric("Відкриття", openingPercent?.let { "$it %" } ?: "—", Modifier.weight(1f))
                HeroMetric("Поріг", "${thresholdLabel(state.criticalThreshold)}°", Modifier.weight(1f))
                HeroMetric(
                    "Режим",
                    if (state.automaticControlEnabled) "AUTO" else "MANUAL",
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun HeroCardPreview() {
    LR_1Theme { HeroCard(SmartBlindState(angle = 42f, actuatorOpeningPercent = 50), 50) }
}
