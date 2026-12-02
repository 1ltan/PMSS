package com.example.lr_1.presentation.monitor.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.lr_1.domain.ble.BleConnectionState
import com.example.lr_1.presentation.monitor.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val SuccessColor = Color(0xFF19734F)
internal val WarningColor = Color(0xFF9A6700)
internal val DangerColor = Color(0xFFB3261E)

internal fun number(value: Float?) =
    if (value == null || !value.isFinite()) "—" else String.format(Locale.US, "%.2f", value)

internal fun blindStateText(openingPercent: Int?) = when (openingPercent) {
    15 -> "Прикрито"
    50 -> "Напіввідкрито"
    100 -> "Відкрито"
    null -> "Очікування даних"
    else -> "Відкрито на $openingPercent %"
}

internal fun sensorStatusText(status: SensorStatus) = when (status) {
    SensorStatus.WAITING -> "Очікування першої події"
    SensorStatus.ACTIVE -> "Зчитування активне"
    SensorStatus.PAUSED -> "Зчитування призупинено"
    SensorStatus.UNAVAILABLE -> "Акселерометр відсутній. Оберіть інший AVD."
    SensorStatus.ERROR -> "Помилка реєстрації сенсора"
}

internal fun connectionText(status: BleConnectionState) = when (status) {
    BleConnectionState.DISCONNECTED -> "Disconnected"
    BleConnectionState.CONNECTING -> "Connecting"
    BleConnectionState.CONNECTED -> "Connected"
}

internal fun connectionColor(status: BleConnectionState) = when (status) {
    BleConnectionState.DISCONNECTED -> DangerColor
    BleConnectionState.CONNECTING -> WarningColor
    BleConnectionState.CONNECTED -> SuccessColor
}

internal fun cloudStatusText(status: CloudSyncStatus) = when (status) {
    CloudSyncStatus.IDLE -> "Очікування"
    CloudSyncStatus.SYNCING -> "Відправлення"
    CloudSyncStatus.SYNCED -> "Синхронізовано"
    CloudSyncStatus.PENDING -> "Pending"
}

@Composable
internal fun cloudStatusColor(status: CloudSyncStatus) = when (status) {
    CloudSyncStatus.SYNCED -> SuccessColor
    CloudSyncStatus.PENDING -> DangerColor
    CloudSyncStatus.SYNCING -> WarningColor
    CloudSyncStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun remoteStatusText(status: RemoteCommandStatus) = when (status) {
    RemoteCommandStatus.IDLE -> "очікування"
    RemoteCommandStatus.POLLING -> "запит"
    RemoteCommandStatus.RECEIVED -> "отримано"
    RemoteCommandStatus.ERROR -> "помилка"
}

internal fun controlSourceText(source: ControlSource) = when (source) {
    ControlSource.AUTOMATIC -> "Керує DecisionEngine"
    ControlSource.MANUAL -> "Остання команда введена вручну"
    ControlSource.CLOUD -> "Остання команда отримана з хмари"
}

internal val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

internal fun formatTime(timestamp: Long?): String = timestamp?.let {
    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(timeFormatter)
} ?: "—"


internal fun thresholdLabel(value: Float): String = value.toString().removeSuffix(".0").replace('.', ',')
