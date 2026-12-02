package com.example.lr_1.presentation.analytics.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.analytics.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun ModelBadge(ready: Boolean, failed: Boolean = false) {
    val (label, color) = when {
        failed -> "Помилка моделі" to AnalyticsDanger
        ready -> "Модель готова" to AnalyticsSuccess
        else -> "Очікування" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = color.copy(alpha = 0.12f), contentColor = color, shape = RoundedCornerShape(50)) {
        Text(
            label,
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ModelBadgePreview() {
    LR_1Theme { ModelBadge(true) }
}
