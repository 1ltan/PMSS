package com.example.lr_1.data.local

import com.example.lr_1.domain.SensorReading

fun SensorReading.toRecord() = SensorRecord(
    deviceId = deviceId,
    timestamp = timestamp,
    sensorValue = value,
    sensorType = type,
    x = x,
    y = y,
    z = z,
    actionTriggered = actionTriggered,
    stateLabel = stateLabel,
    confidence = confidence,
)

fun SensorRecord.toReading() = SensorReading(
    id = id,
    deviceId = deviceId,
    timestamp = timestamp,
    value = sensorValue,
    type = sensorType,
    x = x,
    y = y,
    z = z,
    actionTriggered = actionTriggered,
    stateLabel = stateLabel,
    confidence = confidence,
)
