package com.example.lr_1.presentation.monitor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.presentation.monitor.*
import com.example.lr_1.presentation.theme.LR_1Theme
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BlindsCanvas(openingPercent: Int?, angle: Float?) {
    val windowColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    val frameColor = MaterialTheme.colorScheme.primary
    val blindColor = MaterialTheme.colorScheme.secondary
    val sunColor = MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.fillMaxWidth().height(180.dp).semantics {
        contentDescription = if (openingPercent == null) "Жалюзі очікують дані"
        else "Відкриття жалюзі $openingPercent відсотків, кут ${number(angle)} градусів"
    }) {
        val origin = Offset(size.width * 0.05f, size.height * 0.08f)
        val area = Size(size.width * 0.9f, size.height * 0.84f)
        val radius = androidx.compose.ui.geometry.CornerRadius(18f)
        drawRoundRect(windowColor, origin, area, cornerRadius = radius)
        drawCircle(sunColor, radius = 14.dp.toPx(), center = Offset(area.width * 0.82f, area.height * 0.28f))
        if (angle != null) {
            val radians = Math.toRadians(angle.toDouble())
            val end = Offset(origin.x + area.width / 2, origin.y + area.height / 2)
            val length = area.height * 0.4f
            val start = Offset(
                end.x - (sin(radians) * length).toFloat(),
                end.y - (cos(radians) * length).toFloat(),
            )
            drawLine(sunColor, start, end, strokeWidth = 5.dp.toPx())
        }
        if (openingPercent != null) {
            val step = area.height / 8
            val thickness = step * (0.88f - openingPercent / 100f * 0.75f)
            repeat(8) {
                drawRoundRect(
                    blindColor,
                    Offset(origin.x + 6.dp.toPx(), origin.y + it * step + (step - thickness) / 2),
                    Size(area.width - 12.dp.toPx(), thickness),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f),
                )
            }
        }
        drawRoundRect(frameColor, origin, area, radius, style = Stroke(3.dp.toPx()))
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun BlindsCanvasPreview() {
    LR_1Theme { BlindsCanvas(50, 42f) }
}
