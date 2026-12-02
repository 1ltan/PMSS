package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun CompactStatus(label: String, active: Boolean, warning: Boolean = false) {
    val color = when {
        active -> SuccessColor
        warning -> WarningColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(7.dp)) { drawCircle(color) }
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun CompactStatusPreview() {
    LR_1Theme { CompactStatus("BLE", true) }
}
