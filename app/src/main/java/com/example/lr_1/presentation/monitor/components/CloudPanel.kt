package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun CloudPanel(state: SmartBlindState, onAction: (SmartBlindAction) -> Unit) {
    Panel("Хмарна синхронізація", "Черга зберігається в Room") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard(
                "Статус",
                cloudStatusText(state.cloudSyncStatus),
                "остання: ${formatTime(state.lastCloudSyncAt)}",
                Modifier.weight(1f),
                cloudStatusColor(state.cloudSyncStatus),
            )
            MetricCard(
                "Черга",
                state.pendingRecords.toString(),
                "записів",
                Modifier.weight(1f),
                if (state.pendingRecords > 0) WarningColor else SuccessColor,
            )
        }
        Text(
            "Cloud-команда: ${state.lastRemoteCommand ?: "ще не отримана"} · " +
                remoteStatusText(state.remoteCommandStatus),
            style = MaterialTheme.typography.bodySmall,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onAction(SmartBlindAction.SyncNow) },
                enabled = state.cloudSyncStatus != CloudSyncStatus.SYNCING,
                modifier = Modifier.weight(1f),
            ) { Text("Синхронізувати") }
            OutlinedButton(
                onClick = { onAction(SmartBlindAction.PollRemoteCommand) },
                enabled = state.remoteCommandStatus != RemoteCommandStatus.POLLING,
                modifier = Modifier.weight(1f),
            ) { Text("Отримати команду") }
        }
        if (state.cloudSyncStatus == CloudSyncStatus.PENDING) {
            WarningNotice("Дані залишаються в Room і будуть надіслані після відновлення мережі.")
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun CloudPanelPreview() {
    LR_1Theme { CloudPanel(SmartBlindState(pendingRecords = 3), {}) }
}
