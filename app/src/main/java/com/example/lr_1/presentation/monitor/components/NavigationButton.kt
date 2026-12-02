package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme

@Composable
internal fun NavigationButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(10.dp)) {
            Text(text)
        }
    } else {
        TextButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(10.dp)) {
            Text(text)
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun NavigationButtonPreview() {
    LR_1Theme { NavigationButton("Моніторинг", true, {}) }
}
