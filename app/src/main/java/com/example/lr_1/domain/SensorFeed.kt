package com.example.lr_1.domain

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow

class SensorFeed {
    private val input = MutableSharedFlow<SensorSample>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val samples = input.asSharedFlow()
    private val anomaly = MutableStateFlow(false)
    val isAnomalyActive: Boolean get() = anomaly.value

    fun reportAnomaly(active: Boolean) {
        anomaly.value = active
    }

    fun post(sample: SensorSample) {
        input.tryEmit(sample)
    }
}
