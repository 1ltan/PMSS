package com.example.lr_1

import com.example.lr_1.data.local.SensorRecord
import com.example.lr_1.data.local.SensorRecordDao
import com.example.lr_1.data.remote.CloudGateway
import com.example.lr_1.data.remote.SensorPayload
import com.example.lr_1.data.repository.RoomSensorRepository
import com.example.lr_1.domain.NoNetworkException
import com.example.lr_1.domain.RemoteCommand
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.domain.SyncSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoomSensorRepositoryTest {
    private val database = MemoryDao()
    private val cloud = TestCloud()
    private var online = true
    private val reading = SensorReading(
        deviceId = "SMART-BLIND-19", timestamp = 10L, value = 65f, type = "incidence_angle",
        x = 5f, y = 0f, z = 7f, actionTriggered = true, stateLabel = "Аномалія сенсора", confidence = 0.9f,
    )

    @Test fun offlineRowsSurviveRepositoryRecreationAndSynchronize() = runTest {
        online = false
        val dispatcher = StandardTestDispatcher(testScheduler)
        val offlineRepo = RoomSensorRepository(cloud, { online }, database, dispatcher)
        val id = offlineRepo.enqueue(reading)
        assertTrue(offlineRepo.syncPending().exceptionOrNull() is NoNetworkException)
        assertEquals(1, offlineRepo.observePendingCount().first())
        assertFalse(database.rows.single().synced)

        online = true
        val restoredRepo = RoomSensorRepository(cloud, { online }, database, dispatcher)
        assertEquals(SyncSummary(1, 1), restoredRepo.syncPending().getOrThrow())
        assertEquals(0, restoredRepo.observePendingCount().first())
        assertEquals(reading.copy(id = id), restoredRepo.observeLatest(5).first().single())
        val submitted = cloud.uploaded.single()
        assertEquals(id, submitted.first)
        assertEquals(reading.stateLabel, submitted.second.stateLabel)
        assertEquals(reading.confidence, submitted.second.confidence)
        assertTrue(submitted.second.actionTriggered)
        assertEquals(SyncSummary(0, 0), restoredRepo.syncPending().getOrThrow())
        restoredRepo.clearHistory()
        assertTrue(restoredRepo.observeLatest(5).first().isEmpty())
    }

    @Test fun partialFailureRetriesOnlyPendingRowsAndSerializesSync() = runTest {
        val repository = RoomSensorRepository(cloud, { online }, database, StandardTestDispatcher(testScheduler))
        repository.enqueue(reading)
        val second = repository.enqueue(reading.copy(timestamp = 20))
        cloud.failId = second
        assertSame(cloud.failure, repository.syncPending().exceptionOrNull())
        assertEquals(1, repository.observePendingCount().first())
        cloud.failId = null
        val firstSync = async { repository.syncPending().getOrThrow() }
        val secondSync = async { repository.syncPending().getOrThrow() }
        assertEquals(1, firstSync.await().synced + secondSync.await().synced)
        assertEquals(listOf(1L, 2L), cloud.uploaded.map { it.first })
    }

    @Test fun repositoryPreservesCancellationAndHandlesConfigurationFailures() = runTest {
        val repository = RoomSensorRepository(cloud, { online }, database, StandardTestDispatcher(testScheduler))
        assertNull(repository.readRemoteCommand().getOrThrow())
        cloud.command = RemoteCommand(100, description = "Відкрити")
        assertEquals(cloud.command, repository.readRemoteCommand().getOrThrow())
        online = false
        assertTrue(repository.readRemoteCommand().exceptionOrNull() is NoNetworkException)
        online = true
        assertTrue(runCatching { repository.enqueue(reading.copy(value = Float.NaN)) }.isFailure)
        assertTrue(runCatching { repository.enqueue(reading.copy(z = Float.POSITIVE_INFINITY)) }.isFailure)
        assertTrue(runCatching { repository.observeLatest(0) }.isFailure)
        repository.enqueue(reading)
        cloud.cancel = true
        assertTrue(runCatching { repository.syncPending() }.exceptionOrNull() is CancellationException)
        assertFalse(database.rows.single().synced)
    }

    private class MemoryDao : SensorRecordDao {
        val rows = mutableListOf<SensorRecord>()

        override suspend fun insert(record: SensorRecord): Long {
            val id = rows.size + 1L
            rows += record.copy(id = id)
            return id
        }

        override fun observeLatest(limit: Int) = flow { emit(rows.takeLast(limit)) }
        override fun observePendingCount() = flow { emit(rows.count { !it.synced }) }
        override suspend fun pending(limit: Int) = rows.filter { !it.synced }.take(limit)
        override suspend fun markSynced(id: Long) {
            val index = rows.indexOfFirst { it.id == id }
            rows[index] = rows[index].copy(synced = true)
        }

        override suspend fun deleteAll() {
            rows.clear()
        }
    }

    private class TestCloud : CloudGateway {
        val uploaded = mutableListOf<Pair<Long, SensorPayload>>()
        val failure = IllegalStateException("Service unavailable")
        var failId: Long? = null
        var cancel = false
        var command: RemoteCommand? = null

        override suspend fun upload(id: Long, payload: SensorPayload) {
            if (cancel) throw CancellationException()
            if (id == failId) throw failure
            uploaded += id to payload
        }
        override suspend fun readRemoteCommand() = command
    }
}
