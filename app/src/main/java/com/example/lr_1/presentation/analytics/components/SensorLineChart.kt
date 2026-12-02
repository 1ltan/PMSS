package com.example.lr_1.presentation.analytics.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.presentation.analytics.*
import com.example.lr_1.presentation.theme.LR_1Theme
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun SensorLineChart(records: List<SensorReading>) {
    val modelProducer = remember { CartesianChartModelProducer() }
    val timesById = remember(records) { records.associate { it.id to it.timestamp } }
    val timeFormatter = remember(records, timesById) {
        CartesianValueFormatter { _, value, _ ->
            val timestamp = timesById[value.roundToLong()]
                ?: records.minByOrNull { abs(it.id.toDouble() - value) }?.timestamp
                ?: return@CartesianValueFormatter ""
            Instant.ofEpochMilli(timestamp)
                .atZone(ZoneId.systemDefault())
                .format(chartTimeFormatter)
        }
    }
    LaunchedEffect(records) {
        modelProducer.runTransaction {
            lineModel {
                series(
                    x = records.map(SensorReading::id),
                    y = records.map(SensorReading::value),
                )
            }
        }
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = timeFormatter),
        ),
        modelProducer = modelProducer,
        modifier = Modifier.fillMaxWidth().height(260.dp),
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        animationSpec = null,
        initialAnimationSpec = null,
    )
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun SensorLineChartPreview() {
    LR_1Theme { SensorLineChart(listOf(SensorReading("SMART-BLIND-19", 1_000L, 30f, "incidence_angle", 0f, 0f, 9f, id = 1), SensorReading("SMART-BLIND-19", 2_000L, 54f, "incidence_angle", 0f, 0f, 9f, id = 2))) }
}
