package com.example.lr_1

import com.example.lr_1.domain.Acceleration
import com.example.lr_1.domain.ActuatorResult
import com.example.lr_1.domain.AlarmSettings
import com.example.lr_1.domain.BleScanner
import com.example.lr_1.domain.BlindActuator
import com.example.lr_1.domain.NoNetworkException
import com.example.lr_1.domain.RemoteCommand
import com.example.lr_1.domain.SensorFeed
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.domain.SensorRepository
import com.example.lr_1.domain.SensorSource
import com.example.lr_1.domain.SensorUnavailableException
import com.example.lr_1.domain.SyncSummary
import com.example.lr_1.domain.ble.BleConnectionState
import com.example.lr_1.domain.ble.BleDevice
import com.example.lr_1.domain.ble.IBleConnector
import com.example.lr_1.logging.DiagnosticLogger
import com.example.lr_1.presentation.monitor.CloudSyncStatus
import com.example.lr_1.presentation.monitor.ControlSource
import com.example.lr_1.presentation.monitor.RemoteCommandStatus
import com.example.lr_1.presentation.monitor.SensorStatus
import com.example.lr_1.presentation.monitor.SmartBlindAction
import com.example.lr_1.presentation.monitor.SmartBlindEvent
import com.example.lr_1.presentation.monitor.SmartBlindViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SmartBlindViewModelTest {
    @Test fun thresholdIsValidatedSavedAndReadOnNewModel() = scenario { scope ->
        action(SmartBlindAction.EditCriticalThreshold("abc"))
        action(SmartBlindAction.SaveCriticalThreshold)
        assertTrue(state().thresholdError)
        assertEquals(60f, settings.value)
        action(SmartBlindAction.EditCriticalThreshold("72,5"))
        action(SmartBlindAction.SaveCriticalThreshold)
        scope.runCurrent()
        assertEquals(72.5f, settings.value)
        assertEquals(72.5f, state().criticalThreshold)
        assertFalse(state().thresholdError)
        val recreated = newModel()
        try {
            assertEquals(72.5f, recreated.state.value.criticalThreshold)
        } finally {
            recreated.viewModelScope.cancel()
        }
    }

    @Test fun alarmActsOnceAndKeepsExplicitManualControl() = scenario { scope ->
        action(SmartBlindAction.StartSensor)
        scope.runCurrent()
        action(SmartBlindAction.SearchDevices)
        scope.runCurrent()
        action(SmartBlindAction.ConnectSelected)
        scope.runCurrent()
        assertEquals(BleConnectionState.CONNECTED, state().connectionState)

        samples.emit(Acceleration(9.8f, 0f, 0f))
        scope.runCurrent()
        assertTrue(state().isCritical)
        assertEquals(100, state().actuatorOpeningPercent)
        assertEquals(1, actuator.vibrations)
        assertEquals(listOf("SET_OPENING|100"), ble.writes)

        action(SmartBlindAction.EditCriticalThreshold("65"))
        action(SmartBlindAction.SaveCriticalThreshold)
        scope.runCurrent()
        samples.emit(Acceleration(9.8f, 0f, 0f))
        scope.runCurrent()
        assertEquals(1, actuator.vibrations)

        action(SmartBlindAction.SetManualOpening(50))
        scope.runCurrent()
        assertEquals(ControlSource.MANUAL, state().controlSource)
        samples.emit(Acceleration(9.8f, 0f, 0f))
        scope.runCurrent()
        assertEquals(50, state().actuatorOpeningPercent)
        assertEquals(1, actuator.vibrations)
        action(SmartBlindAction.SetAutomaticControl(true))
        samples.emit(Acceleration(9.8f, 0f, 0f))
        scope.runCurrent()
        assertEquals(2, actuator.vibrations)

        action(SmartBlindAction.StopSensor)
        scope.runCurrent()
        assertEquals(SensorStatus.PAUSED, state().sensorStatus)
    }

    @Test fun cloudErrorsAreLoggedWithOriginalExceptionAndUserGetsSafeText() = scenario { scope ->
        val events = mutableListOf<SmartBlindEvent>()
        scope.backgroundScope.launch { model.events.collect { events += it } }
        val failure = IllegalArgumentException("technical JSON detail")
        repository.remote = Result.failure(failure)
        action(SmartBlindAction.PollRemoteCommand)
        scope.runCurrent()
        assertEquals(RemoteCommandStatus.ERROR, state().remoteCommandStatus)
        assertSame(failure, errors.last())
        assertEquals(SmartBlindEvent.ShowMessage("Something went wrong"), events.last())
        repository.remote = Result.success(RemoteCommand(openingPercent = 15, description = "Закрити"))
        action(SmartBlindAction.PollRemoteCommand)
        scope.runCurrent()
        assertEquals(RemoteCommandStatus.RECEIVED, state().remoteCommandStatus)
        assertEquals(ControlSource.CLOUD, state().controlSource)
        assertEquals(15, state().actuatorOpeningPercent)

        repository.sync = Result.failure(NoNetworkException())
        action(SmartBlindAction.SyncNow)
        scope.runCurrent()
        assertEquals(CloudSyncStatus.PENDING, state().cloudSyncStatus)
        repository.sync = Result.success(SyncSummary(3, 3))
        action(SmartBlindAction.SyncNow)
        scope.runCurrent()
        assertEquals(CloudSyncStatus.SYNCED, state().cloudSyncStatus)
        assertNotNull(state().lastCloudSyncAt)
    }

    @Test fun sensorAvailabilityAndFlashlightPermissionAreHandledWithoutCrashing() = scenario { scope ->
        val events = mutableListOf<SmartBlindEvent>()
        scope.backgroundScope.launch { model.events.collect { events += it } }
        unavailable = true
        action(SmartBlindAction.StartSensor)
        scope.runCurrent()
        assertEquals(SensorStatus.UNAVAILABLE, state().sensorStatus)
        assertTrue(errors.last() is SensorUnavailableException)
        scope.advanceTimeBy(5_001L)
        scope.runCurrent()
        assertEquals(CloudSyncStatus.SYNCED, state().cloudSyncStatus)
        action(SmartBlindAction.SetFlashlight(true))
        scope.runCurrent()
        assertEquals(SmartBlindEvent.RequestCameraPermission, events.last())
        action(SmartBlindAction.CameraPermissionResult(false))
        scope.runCurrent()
        assertFalse(state().flashlightEnabled)
        actuator.permitted = true
        action(SmartBlindAction.SetFlashlight(true))
        scope.runCurrent()
        assertTrue(state().flashlightEnabled)
        assertEquals(listOf(true), actuator.flashlight)
        action(SmartBlindAction.TriggerVibration)
        scope.runCurrent()
        assertEquals(1, actuator.vibrations)
    }

    private fun scenario(block: suspend Fixture.(TestScope) -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val fixture = Fixture()
        try {
            fixture.block(this)
        } finally {
            fixture.model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class Fixture {
        val repository = TestRepository()
        val settings = TestSettings()
        val actuator = TestActuator()
        val ble = TestBle()
        val samples = MutableSharedFlow<Acceleration>(extraBufferCapacity = 4)
        var unavailable = false
        val errors = mutableListOf<Throwable>()
        val model = newModel()

        fun newModel(): SmartBlindViewModel = SmartBlindViewModel(
            sensorReader = object : SensorSource {
                override fun readings() = if (unavailable) flow { throw SensorUnavailableException() } else samples
            },
            repository = repository,
            actuator = actuator,
            scanner = object : BleScanner {
                override suspend fun scan() = listOf(BleDevice("hub", "Hub", -47))
            },
            connector = ble,
            settings = settings,
            sensorFeed = SensorFeed(),
            logger = object : DiagnosticLogger {
                override fun debug(tag: String, message: String) = Unit
                override fun error(tag: String, message: String, failure: Throwable) {
                    errors += failure
                }
            },
        )

        fun action(action: SmartBlindAction) = model.onAction(action)
        fun state() = model.state.value
    }

    private class TestSettings : AlarmSettings {
        var value = 60f
        override fun loadThreshold() = value
        override suspend fun saveThreshold(value: Float) { this.value = value }
    }

    private class TestActuator : BlindActuator {
        var vibrations = 0
        var permitted = false
        val flashlight = mutableListOf<Boolean>()
        override fun triggerVibration(): ActuatorResult {
            vibrations++
            return ActuatorResult(true, true, "Vibrate")
        }
        override fun hasFlashlight() = true
        override fun hasCameraPermission() = permitted
        override fun setFlashlight(enabled: Boolean): ActuatorResult {
            flashlight += enabled
            return ActuatorResult(true, true, "Flashlight")
        }
    }

    private class TestBle : IBleConnector {
        override val connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
        override val notifications = MutableSharedFlow<String>()
        val writes = mutableListOf<String>()
        override suspend fun connect(device: BleDevice) {
            connectionState.value = BleConnectionState.CONNECTED
        }
        override suspend fun disconnect() {
            connectionState.value = BleConnectionState.DISCONNECTED
        }
        override suspend fun readData() = "CONNECTED"
        override suspend fun sendData(data: String) {
            writes += data
        }
    }

    private class TestRepository : SensorRepository {
        var sync = Result.success(SyncSummary(0, 0))
        var remote: Result<RemoteCommand?> = Result.success(null)
        override fun observeLatest(limit: Int) = flowOf(emptyList<SensorReading>())
        override fun observePendingCount() = flowOf(0)
        override suspend fun enqueue(reading: SensorReading) = 1L
        override suspend fun syncPending() = sync
        override suspend fun readRemoteCommand() = remote
        override suspend fun clearHistory() = Unit
    }
}
