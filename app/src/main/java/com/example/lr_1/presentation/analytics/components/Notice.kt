package com.example.lr_1.presentation.analytics.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.analytics.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun Notice(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp)) {
        Text(text, Modifier.fillMaxWidth().padding(12.dp), color = color)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun NoticePreview() {
    LR_1Theme { Notice("Виявлено аномалію", AnalyticsDanger) }
}
