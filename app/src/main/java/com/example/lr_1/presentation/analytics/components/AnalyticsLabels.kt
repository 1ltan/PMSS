package com.example.lr_1.presentation.analytics.components

import androidx.compose.ui.graphics.Color
import com.example.lr_1.presentation.analytics.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal val AnalyticsSuccess = Color(0xFF19734F)
internal val AnalyticsDanger = Color(0xFFB3261E)

internal val chartTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

internal fun formatTime(timestamp: Long): String = Instant.ofEpochMilli(timestamp)
    .atZone(ZoneId.systemDefault())
    .format(chartTimeFormatter)
