package com.example.lr_1.presentation.monitor.components

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun OpeningButton(
    label: String,
    percent: Int,
    onAction: (SmartBlindAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = { onAction(SmartBlindAction.SetManualOpening(percent)) },
        modifier = modifier,
    ) { Text(label) }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun OpeningButtonPreview() {
    LR_1Theme { OpeningButton("50 %", 50, {}, Modifier) }
}
