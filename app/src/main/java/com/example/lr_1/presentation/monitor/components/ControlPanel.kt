package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun ControlPanel(state: SmartBlindState, onAction: (SmartBlindAction) -> Unit) {
    Panel("Smart-сценарій", "Автоматизація та ручне керування") {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Автоматичний режим", style = MaterialTheme.typography.titleMedium)
                Text(
                    controlSourceText(state.controlSource),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = state.automaticControlEnabled,
                onCheckedChange = { onAction(SmartBlindAction.SetAutomaticControl(it)) },
            )
        }
        Text(
            "Якщо кут ≥ ${thresholdLabel(state.criticalThreshold)}°, відкрити жалюзі на 100 %",
            color = if (state.isCritical) DangerColor else MaterialTheme.colorScheme.onSurface,
        )
        ThresholdInput(state, onAction)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OpeningButton("15 %", 15, onAction, Modifier.weight(1f))
            OpeningButton("50 %", 50, onAction, Modifier.weight(1f))
            OpeningButton("100 %", 100, onAction, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.TriggerVibration) },
                modifier = Modifier.weight(1f),
            ) { Text("Вібрація") }
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.SetFlashlight(!state.flashlightEnabled)) },
                modifier = Modifier.weight(1f),
            ) { Text(if (state.flashlightEnabled) "Ліхтарик: ON" else "Ліхтарик: OFF") }
        }
        Text(
            if (state.flashlightHardwareAvailable) "Camera flash доступний"
            else "На цьому пристрої ліхтарик імітується у UI",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ControlPanelPreview() {
    LR_1Theme { ControlPanel(SmartBlindState(), {}) }
}
