package com.example.lr_1.data.repository

import com.example.lr_1.data.local.SensorRecordDao
import com.example.lr_1.data.local.toReading
import com.example.lr_1.data.local.toRecord
import com.example.lr_1.data.remote.CloudGateway
import com.example.lr_1.data.remote.toPayload
import com.example.lr_1.domain.NoNetworkException
import com.example.lr_1.domain.RemoteCommand
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.domain.SensorRepository
import com.example.lr_1.domain.SyncSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class RoomSensorRepository internal constructor(
    private val cloud: CloudGateway,
    private val isOnline: () -> Boolean,
    private val dao: SensorRecordDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SensorRepository {
    private val syncLock = Mutex()

    override fun observeLatest(limit: Int): Flow<List<SensorReading>> {
        require(limit > 0)
        return dao.observeLatest(limit).map { records -> records.map { it.toReading() } }
    }

    override fun observePendingCount(): Flow<Int> = dao.observePendingCount()

    override suspend fun enqueue(reading: SensorReading): Long = withContext(io) {
        require(reading.value.isFinite())
        require(reading.x.isFinite() && reading.y.isFinite() && reading.z.isFinite())
        dao.insert(reading.toRecord())
    }

    override suspend fun syncPending(): Result<SyncSummary> = withContext(io) {
        syncLock.withLock {
            outcome {
                val pending = dao.pending(MAX_SYNC_BATCH)
                if (pending.isNotEmpty() && !isOnline()) throw NoNetworkException()
                pending.forEach { record ->
                    cloud.upload(record.id, record.toReading().toPayload())
                    dao.markSynced(record.id)
                }
                SyncSummary(attempted = pending.size, synced = pending.size)
            }
        }
    }

    override suspend fun readRemoteCommand(): Result<RemoteCommand?> = withContext(io) {
        outcome {
            if (!isOnline()) throw NoNetworkException()
            cloud.readRemoteCommand()
        }
    }

    override suspend fun clearHistory() = withContext(io) {
        syncLock.withLock { dao.deleteAll() }
    }

    private inline fun <T> outcome(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Result.failure(failure)
    }

    private companion object {
        const val MAX_SYNC_BATCH = 100
    }
}
