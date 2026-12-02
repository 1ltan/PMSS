package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun BleTerminalPanel(state: SmartBlindState, onAction: (SmartBlindAction) -> Unit) {
    Panel("BLE-термінал", "READ · WRITE · NOTIFY") {
        Box(
            Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(Color(0xFF101815), RoundedCornerShape(12.dp))
                .padding(14.dp),
        ) {
            Text(
                text = state.terminalLines.joinToString("\n").ifEmpty {
                    "Журнал обміну порожній\nLogcat tag: SmartBlindsBLE"
                },
                color = Color(0xFFB6F1D5),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
        }
        TextButton(
            onClick = { onAction(SmartBlindAction.ClearTerminal) },
            modifier = Modifier.align(Alignment.End),
        ) { Text("Очистити журнал") }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun BleTerminalPanelPreview() {
    LR_1Theme { BleTerminalPanel(SmartBlindState(), {}) }
}
