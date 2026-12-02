package com.example.lr_1.presentation.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.domain.Acceleration
import com.example.lr_1.domain.BlindPosition
import com.example.lr_1.domain.ble.BleConnectionState
import com.example.lr_1.domain.ble.BleDevice
import com.example.lr_1.presentation.analytics.SensorAnalyticsState
import com.example.lr_1.presentation.monitor.components.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
fun SmartBlindContent(
    state: SmartBlindState,
    analyticsState: SensorAnalyticsState = SensorAnalyticsState(),
    onAction: (SmartBlindAction) -> Unit,
) {
    val actualOpening = state.actuatorOpeningPercent ?: state.position?.openingPercent
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HeroCard(state, actualOpening)

        PredictionPanel(analyticsState)
        SensorPanel(state)
        ControlPanel(state, onAction)
        CloudPanel(state, onAction)
        RecentReadingsPanel(analyticsState)
        BlePanel(state, onAction)
        BleTerminalPanel(state, onAction)
    }
}

@Preview(showBackground = true)
@Composable
private fun SmartBlindPreview() {
    LR_1Theme {
        SmartBlindContent(
            state = SmartBlindState(
                raw = Acceleration(6.94f, 0f, 6.94f),
                angle = 45f,
                position = BlindPosition.HALF_OPEN,
                sensorStatus = SensorStatus.ACTIVE,
                samples = 120,
                actuatorOpeningPercent = 50,
                cloudSyncStatus = CloudSyncStatus.SYNCED,
                devices = listOf(BleDevice("MOCK-SBC-19", "Smart Blind Hub #19", -47)),
                selectedDevice = BleDevice("MOCK-SBC-19", "Smart Blind Hub #19", -47),
                connectionState = BleConnectionState.CONNECTED,
                terminalLines = listOf("12:00:00  NOTIFY ACK|SET_OPENING|50"),
            ),
            onAction = {},
        )
    }
}
