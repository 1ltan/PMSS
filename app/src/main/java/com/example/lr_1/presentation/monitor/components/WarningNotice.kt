package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun WarningNotice(text: String) {
    Surface(color = WarningColor.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp)) {
        Text(text, Modifier.fillMaxWidth().padding(12.dp), color = WarningColor)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun WarningNoticePreview() {
    LR_1Theme { WarningNotice("Очікуємо мережу") }
}
