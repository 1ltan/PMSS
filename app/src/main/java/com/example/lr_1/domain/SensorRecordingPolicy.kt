package com.example.lr_1.domain

import kotlin.math.abs

class SensorRecordingPolicy {
    private var lastSavedAt: Long? = null
    private var lastSavedValue: Float? = null

    fun interval(prediction: BlindStatePrediction?): Long =
        if (prediction?.state == BlindStateClass.RAPID_CHANGE) 250L else NORMAL_INTERVAL_MS

    fun shouldRecord(sample: SensorSample, prediction: BlindStatePrediction?): Boolean {
        val elapsed = lastSavedAt?.let { sample.timestamp - it }
        val change = lastSavedValue?.let { abs(sample.sensorValue - it) }
        return sample.actionTriggered || elapsed == null || elapsed < 0 ||
            elapsed >= interval(prediction) || (change != null && change >= 1f)
    }

    fun recordSaved(sample: SensorSample) {
        lastSavedAt = sample.timestamp
        lastSavedValue = sample.sensorValue
    }

    fun reset() {
        lastSavedAt = null
        lastSavedValue = null
    }

    companion object {
        const val NORMAL_INTERVAL_MS = 1_000L
    }
}
