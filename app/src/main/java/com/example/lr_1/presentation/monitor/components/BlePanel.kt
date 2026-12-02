package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.domain.ble.BleConnectionState
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun BlePanel(state: SmartBlindState, onAction: (SmartBlindAction) -> Unit) {
    Panel("Mock BLE", "Smart Blind Hub #19") {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    state.selectedDevice?.name ?: "Пристрій не вибрано",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    state.selectedDevice?.let { "${it.signalStrengthDbm} dBm · ${it.id}" }
                        ?: "Виконайте пошук віртуального хаба",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPill(connectionText(state.connectionState), connectionColor(state.connectionState))
        }
        Button(
            onClick = { onAction(SmartBlindAction.SearchDevices) },
            enabled = !state.isScanning,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isScanning) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Сканування…")
            } else {
                Text("Пошук пристроїв")
            }
        }
        state.devices.forEach { device ->
            val selected = device.id == state.selectedDevice?.id
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.SelectDevice(device)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (selected) "Вибрано: ${device.name}" else device.name) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onAction(SmartBlindAction.ConnectSelected) },
                enabled = state.selectedDevice != null &&
                    state.connectionState == BleConnectionState.DISCONNECTED,
                modifier = Modifier.weight(1f),
            ) { Text("Підключити") }
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.Disconnect) },
                enabled = state.connectionState != BleConnectionState.DISCONNECTED,
                modifier = Modifier.weight(1f),
            ) { Text("Відключити") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.SendCurrentPosition) },
                enabled = state.connectionState == BleConnectionState.CONNECTED && state.position != null,
                modifier = Modifier.weight(1f),
            ) { Text("Надіслати стан") }
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.ReadRemoteStatus) },
                enabled = state.connectionState == BleConnectionState.CONNECTED,
                modifier = Modifier.weight(1f),
            ) { Text("Read status") }
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun BlePanelPreview() {
    LR_1Theme { BlePanel(SmartBlindState(), {}) }
}
