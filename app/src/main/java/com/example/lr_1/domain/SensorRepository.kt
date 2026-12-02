package com.example.lr_1.domain

import kotlinx.coroutines.flow.Flow

interface SensorRepository {
    fun observeLatest(limit: Int): Flow<List<SensorReading>>
    fun observePendingCount(): Flow<Int>
    suspend fun enqueue(reading: SensorReading): Long
    suspend fun syncPending(): Result<SyncSummary>
    suspend fun readRemoteCommand(): Result<RemoteCommand?>
    suspend fun clearHistory()
}

data class SensorReading(
    val deviceId: String,
    val timestamp: Long,
    val value: Float,
    val type: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val actionTriggered: Boolean = false,
    val stateLabel: String? = null,
    val confidence: Float? = null,
    val id: Long = 0,
)

data class RemoteCommand(
    val openingPercent: Int? = null,
    val flashlightEnabled: Boolean? = null,
    val description: String,
)

data class SyncSummary(val attempted: Int, val synced: Int)

class NoNetworkException : IllegalStateException("Немає підтвердженого інтернет-з’єднання")
