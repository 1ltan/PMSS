package com.example.lr_1.domain

data class SensorSample(
    val timestamp: Long,
    val raw: Acceleration,
    val sensorValue: Float,
    val actionTriggered: Boolean,
)
