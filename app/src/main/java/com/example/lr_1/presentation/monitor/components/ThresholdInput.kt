package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun ThresholdInput(state: SmartBlindState, onAction: (SmartBlindAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = state.thresholdDraft,
            onValueChange = { onAction(SmartBlindAction.EditCriticalThreshold(it)) },
            label = { Text("Поріг тривоги, °") },
            supportingText = {
                Text(if (state.thresholdError) "Введіть число від 5 до 85 °" else "Діапазон від 5 до 85 °")
            },
            isError = state.thresholdError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            enabled = !state.savingThreshold,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onAction(SmartBlindAction.SaveCriticalThreshold) },
            enabled = !state.savingThreshold,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Зберегти поріг") }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ThresholdInputPreview() {
    LR_1Theme { ThresholdInput(SmartBlindState(), {}) }
}
