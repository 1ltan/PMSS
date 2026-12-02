package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
internal fun AppHeader(
    state: SmartBlindState,
    analyticsVisible: Boolean,
    onMonitoring: () -> Unit,
    onAnalytics: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Smart Blinds", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Автономний контролер · варіант 19",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = if (state.isCritical) "Критичний стан" else "Система активна",
                    color = if (state.isCritical) DangerColor else SuccessColor,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactStatus("SENSOR", state.sensorStatus == SensorStatus.ACTIVE)
                CompactStatus(
                    "CLOUD",
                    state.cloudSyncStatus == CloudSyncStatus.SYNCED,
                    state.cloudSyncStatus == CloudSyncStatus.PENDING,
                )
                CompactStatus("BLE", state.connectionState == BleConnectionState.CONNECTED)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NavigationButton("Моніторинг", !analyticsVisible, onMonitoring, Modifier.weight(1f))
                NavigationButton("Аналітика", analyticsVisible, onAnalytics, Modifier.weight(1f))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun AppHeaderPreview() {
    LR_1Theme { AppHeader(SmartBlindState(sensorStatus = SensorStatus.ACTIVE), false, {}, {}) }
}
