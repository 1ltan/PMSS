package com.example.lr_1.presentation.analytics

import com.example.lr_1.domain.SensorReading
import com.example.lr_1.domain.SensorRecordingPolicy
import com.example.lr_1.domain.BlindStatePrediction

data class SensorAnalyticsState(
    val records: List<SensorReading> = emptyList(),
    val prediction: BlindStatePrediction? = null,
    val modelReady: Boolean = false,
    val modelError: String? = null,
    val databaseError: String? = null,
    val windowSamples: Int = 0,
    val recordingIntervalMs: Long = SensorRecordingPolicy.NORMAL_INTERVAL_MS,
    val anomalyDetected: Boolean = false,
)

sealed interface AnalyticsAction {
    data object ClearHistory : AnalyticsAction
}

sealed interface AnalyticsEvent {
    data class ShowMessage(val text: String) : AnalyticsEvent
}
