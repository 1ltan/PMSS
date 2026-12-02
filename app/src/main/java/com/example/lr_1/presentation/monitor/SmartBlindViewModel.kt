package com.example.lr_1.presentation.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lr_1.domain.BlindActuator
import com.example.lr_1.domain.AlarmSettings
import com.example.lr_1.domain.AlarmLatch
import com.example.lr_1.domain.EvaluateSensorReading
import com.example.lr_1.domain.NoNetworkException
import com.example.lr_1.domain.SensorFeed
import com.example.lr_1.domain.SensorRepository
import com.example.lr_1.domain.parseAlarmThreshold
import com.example.lr_1.logging.DiagnosticLogger
import com.example.lr_1.logging.UNEXPECTED_ERROR
import com.example.lr_1.domain.SensorSample
import com.example.lr_1.domain.Acceleration
import com.example.lr_1.domain.SensorRegistrationException
import com.example.lr_1.domain.SensorSource
import com.example.lr_1.domain.SensorUnavailableException
import com.example.lr_1.domain.ble.BleConnectionState
import com.example.lr_1.domain.ble.BleDevice
import com.example.lr_1.domain.ble.IBleConnector
import com.example.lr_1.domain.BleScanner
import com.example.lr_1.domain.ble.BlindCommand
import com.example.lr_1.domain.RemoteCommand
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive

class SmartBlindViewModel(
    private val sensorReader: SensorSource,
    private val repository: SensorRepository,
    private val actuator: BlindActuator,
    private val scanner: BleScanner,
    private val connector: IBleConnector,
    private val settings: AlarmSettings,
    private val sensorFeed: SensorFeed,
    private val logger: DiagnosticLogger,
) : ViewModel() {
    private val initialThreshold = settings.loadThreshold()
    private val evaluateReading = EvaluateSensorReading(initialThreshold)
    private val alarmLatch = AlarmLatch()
    private val _state = MutableStateFlow(
        SmartBlindState(
            flashlightHardwareAvailable = actuator.hasFlashlight(),
            criticalThreshold = initialThreshold,
            thresholdDraft = initialThreshold.toString().removeSuffix(".0"),
        )
    )
    val state: StateFlow<SmartBlindState> = _state.asStateFlow()

    private val _events = Channel<SmartBlindEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var sensorJob: Job? = null
    private var scanJob: Job? = null
    private var cloudSyncJob: Job? = null
    private var commandPollingJob: Job? = null
    private var uploadJob: Job? = null
    private var commandRequestJob: Job? = null
    private var pendingFlashlightSource: ControlSource? = null
    private var lastAutomaticBleOpening: Int? = null

    init {
        observeBleState()
        observeNotifications()
        observePendingRecords()
    }

    /** Єдиний вхід у ViewModel: UI та Activity надсилають лише Action. */
    fun onAction(action: SmartBlindAction) {
        when (action) {
            SmartBlindAction.StartSensor -> startSensor()
            SmartBlindAction.StopSensor -> stopSensor()
            SmartBlindAction.SearchDevices -> searchDevices()
            is SmartBlindAction.SelectDevice -> selectDevice(action.device)
            SmartBlindAction.ConnectSelected -> connectSelected()
            SmartBlindAction.Disconnect -> disconnect()
            SmartBlindAction.SendCurrentPosition -> sendCurrentPosition()
            SmartBlindAction.ReadRemoteStatus -> readRemoteStatus()
            SmartBlindAction.ClearTerminal -> _state.update { it.copy(terminalLines = emptyList()) }
            SmartBlindAction.SyncNow -> uploadLatestReading(showFailure = true)
            SmartBlindAction.PollRemoteCommand -> pollRemoteCommand()
            is SmartBlindAction.SetAutomaticControl -> setAutomaticControl(action.enabled)
            is SmartBlindAction.EditCriticalThreshold -> _state.update {
                it.copy(thresholdDraft = action.text.take(24), thresholdError = false)
            }
            SmartBlindAction.SaveCriticalThreshold -> saveCriticalThreshold()
            is SmartBlindAction.SetManualOpening -> setManualOpening(action.percent)
            SmartBlindAction.TriggerVibration -> triggerVibration()
            is SmartBlindAction.SetFlashlight -> setFlashlight(action.enabled, ControlSource.MANUAL)
            is SmartBlindAction.CameraPermissionResult -> handleCameraPermission(action.granted)
        }
    }

    private fun startSensor() {
        if (sensorJob?.isActive == true) return
        evaluateReading.restartSensor()
        _state.update {
            it.copy(
                raw = null,
                angle = null,
                position = null,
                sensorStatus = SensorStatus.WAITING,
                invalidReading = false,
            )
        }
        sensorJob = viewModelScope.launch {
            sensorReader.readings()
                .catch { error ->
                    logger.error(LOG_TAG, "Sensor stream failed", error)
                    when (error) {
                        is SensorUnavailableException ->
                            _state.update { it.copy(sensorStatus = SensorStatus.UNAVAILABLE) }
                        is SensorRegistrationException ->
                            _state.update { it.copy(sensorStatus = SensorStatus.ERROR) }
                        is CancellationException -> throw error
                        else -> {
                            emitMessage(UNEXPECTED_ERROR)
                            _state.update { it.copy(sensorStatus = SensorStatus.ERROR) }
                        }
                    }
                }
                .collect(::handleReading)
        }
        startCloudLoops()
    }

    private fun stopSensor() {
        sensorJob?.cancel()
        sensorJob = null
        cloudSyncJob?.cancel()
        cloudSyncJob = null
        commandPollingJob?.cancel()
        commandPollingJob = null
        uploadJob?.cancel()
        uploadJob = null
        commandRequestJob?.cancel()
        commandRequestJob = null
        _state.update { it.copy(sensorStatus = SensorStatus.PAUSED) }
    }

    private fun handleReading(raw: Acceleration) {
        val evaluated = evaluateReading(raw)
        val angle = evaluated?.angle
        val position = evaluated?.position
        val decision = evaluated?.decision
        val isCritical = decision?.let { it.isCritical || sensorFeed.isAnomalyActive }
        val automaticOpening = decision?.let { if (isCritical == true) 100 else it.openingPercent }
        val oldPosition = _state.value.position
        if (position != null && position != oldPosition) {
            logger.debug(LOG_TAG, "angle=$angle position=$position opening=${position.openingPercent}%")
        }
        _state.update {
            it.copy(
                raw = raw,
                angle = angle,
                position = position ?: it.position,
                sensorStatus = SensorStatus.ACTIVE,
                samples = it.samples + 1,
                invalidReading = angle == null,
                isCritical = isCritical ?: it.isCritical,
                actuatorOpeningPercent = if (it.automaticControlEnabled) {
                    automaticOpening ?: it.actuatorOpeningPercent
                } else {
                    it.actuatorOpeningPercent
                },
                controlSource = if (it.automaticControlEnabled && decision != null) {
                    ControlSource.AUTOMATIC
                } else {
                    it.controlSource
                },
            )
        }
        val newAlarm = isCritical != null && alarmLatch.update(isCritical && _state.value.automaticControlEnabled)
        val triggered = if (newAlarm) {
            val result = actuator.triggerVibration()
            addLog("ACTUATOR AUTO_VIBRATION: ${result.message}")
            emitMessage(result.message)
            result.applied
        } else {
            false
        }
        if (angle != null) {
            sensorFeed.post(SensorSample(System.currentTimeMillis(), raw, angle, triggered))
        }
        if (
            _state.value.automaticControlEnabled &&
            automaticOpening != null &&
            _state.value.connectionState == BleConnectionState.CONNECTED &&
            (automaticOpening != lastAutomaticBleOpening || newAlarm)
        ) {
            lastAutomaticBleOpening = automaticOpening
            send(BlindCommand.SetOpening(automaticOpening))
        }
    }

    private fun startCloudLoops() {
        if (cloudSyncJob == null) {
            cloudSyncJob = viewModelScope.launch {
                while (currentCoroutineContext().isActive) {
                    delay(CLOUD_SYNC_INTERVAL_MS)
                    uploadLatestReading()
                }
            }
        }
        if (commandPollingJob == null) {
            commandPollingJob = viewModelScope.launch {
                pollRemoteCommand(showFailure = false)
                while (currentCoroutineContext().isActive) {
                    delay(COMMAND_POLL_INTERVAL_MS)
                    pollRemoteCommand(showFailure = false)
                }
            }
        }
    }

    private fun uploadLatestReading(showFailure: Boolean = false) {
        if (uploadJob?.isActive == true) return
        uploadJob = viewModelScope.launch {
            val wasPending = _state.value.cloudSyncStatus == CloudSyncStatus.PENDING
            _state.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCING) }
            repository.syncPending()
                .onSuccess { summary ->
                    _state.update {
                        it.copy(
                            cloudSyncStatus = CloudSyncStatus.SYNCED,
                            lastCloudSyncAt = if (summary.synced > 0) {
                                System.currentTimeMillis()
                            } else {
                                it.lastCloudSyncAt
                            },
                        )
                    }
                    if (summary.synced > 0) {
                        addLog("CLOUD SYNC ${summary.synced}/${summary.attempted} records")
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(cloudSyncStatus = CloudSyncStatus.PENDING) }
                    logger.error(LOG_TAG, "Cloud sync pending", error)
                    if (!wasPending || (showFailure && error !is NoNetworkException)) {
                        emitMessage(if (error is NoNetworkException) "Синхронізація очікує мережу" else UNEXPECTED_ERROR)
                    }
                }
        }
    }

    private fun pollRemoteCommand(showFailure: Boolean = true) {
        if (commandRequestJob?.isActive == true) return
        commandRequestJob = viewModelScope.launch {
            _state.update { it.copy(remoteCommandStatus = RemoteCommandStatus.POLLING) }
            repository.readRemoteCommand()
                .onSuccess { command ->
                    if (command != null) {
                        applyRemoteCommand(command)
                    } else {
                        _state.update { it.copy(remoteCommandStatus = RemoteCommandStatus.IDLE) }
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(remoteCommandStatus = RemoteCommandStatus.ERROR) }
                    logger.error(LOG_TAG, "Cloud command request failed", error)
                    if (showFailure) {
                        emitMessage(if (error is NoNetworkException) "Немає інтернет-з’єднання" else UNEXPECTED_ERROR)
                    }
                }
        }
    }

    private fun applyRemoteCommand(command: RemoteCommand) {
        _state.update {
            it.copy(
                remoteCommandStatus = RemoteCommandStatus.RECEIVED,
                lastRemoteCommand = command.description,
            )
        }
        command.openingPercent?.let { percent ->
            _state.update {
                it.copy(
                    automaticControlEnabled = false,
                    actuatorOpeningPercent = percent,
                    controlSource = ControlSource.CLOUD,
                )
            }
            if (_state.value.connectionState == BleConnectionState.CONNECTED) {
                send(BlindCommand.SetOpening(percent))
            }
        }
        command.flashlightEnabled?.let { setFlashlight(it, ControlSource.CLOUD) }
        addLog("CLOUD COMMAND ${command.description}")
    }

    private fun setAutomaticControl(enabled: Boolean) {
        if (enabled == _state.value.automaticControlEnabled) return
        if (enabled) {
            evaluateReading.enableAutomaticControl()
            lastAutomaticBleOpening = null
        } else {
            alarmLatch.update(false)
        }
        _state.update { current ->
            current.copy(
                automaticControlEnabled = enabled,
                actuatorOpeningPercent = if (enabled) {
                    current.position?.openingPercent ?: current.actuatorOpeningPercent
                } else {
                    current.actuatorOpeningPercent
                },
                controlSource = if (enabled) ControlSource.AUTOMATIC else current.controlSource,
            )
        }
    }

    private fun saveCriticalThreshold() {
        val current = _state.value
        if (current.savingThreshold) return
        val degrees = parseAlarmThreshold(current.thresholdDraft)
        if (degrees == null) {
            _state.update { it.copy(thresholdError = true) }
            return
        }
        if (degrees == current.criticalThreshold) return
        _state.update { it.copy(savingThreshold = true, thresholdError = false) }
        viewModelScope.launch {
            try {
                settings.saveThreshold(degrees)
                evaluateReading.updateThreshold(degrees)
                _state.update { it.copy(criticalThreshold = degrees) }
                addLog("RULE threshold=$degrees degrees")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                showTechnicalError("Save alarm threshold", failure)
            } finally {
                _state.update { it.copy(savingThreshold = false) }
            }
        }
    }

    private fun setManualOpening(percent: Int) {
        if (percent !in 0..100) {
            emitMessage("Положення жалюзі має бути від 0 до 100 %")
            return
        }
        _state.update {
            it.copy(
                automaticControlEnabled = false,
                actuatorOpeningPercent = percent,
                controlSource = ControlSource.MANUAL,
            )
        }
        if (_state.value.connectionState == BleConnectionState.CONNECTED) {
            send(BlindCommand.SetOpening(percent))
        }
        addLog("ACTUATOR MANUAL_OPENING $percent")
    }

    private fun triggerVibration() {
        val result = actuator.triggerVibration()
        addLog("ACTUATOR VIBRATION: ${result.message}")
        emitMessage(result.message)
    }

    private fun setFlashlight(enabled: Boolean, source: ControlSource) {
        if (enabled && actuator.hasFlashlight() && !actuator.hasCameraPermission()) {
            if (source != ControlSource.MANUAL) {
                _state.update {
                    it.copy(
                        flashlightEnabled = false,
                        flashlightHardwareAvailable = true,
                        controlSource = source,
                    )
                }
                addLog("ACTUATOR FLASHLIGHT=true skipped: CAMERA permission requires a user action")
                return
            }
            pendingFlashlightSource = source
            viewModelScope.launch { _events.send(SmartBlindEvent.RequestCameraPermission) }
            return
        }
        if (!enabled && actuator.hasFlashlight() && !actuator.hasCameraPermission()) {
            _state.update { it.copy(flashlightEnabled = false, controlSource = source) }
            addLog("ACTUATOR FLASHLIGHT=false: hardware was not controlled without CAMERA permission")
            return
        }
        val result = actuator.setFlashlight(enabled)
        _state.update {
            it.copy(
                flashlightEnabled = if (result.applied || !result.hardwareAvailable) enabled else it.flashlightEnabled,
                flashlightHardwareAvailable = result.hardwareAvailable,
                controlSource = source,
            )
        }
        addLog("ACTUATOR FLASHLIGHT=$enabled: ${result.message}")
        if (!result.applied && source == ControlSource.MANUAL) emitMessage(result.message)
    }

    private fun handleCameraPermission(granted: Boolean) {
        val source = pendingFlashlightSource ?: ControlSource.MANUAL
        pendingFlashlightSource = null
        if (granted) {
            setFlashlight(true, source)
        } else {
            emitMessage("Без дозволу CAMERA апаратний ліхтарик недоступний")
        }
    }

    private fun searchDevices() {
        if (scanJob != null) return
        scanJob = viewModelScope.launch {
            _state.update { it.copy(isScanning = true, devices = emptyList(), selectedDevice = null) }
            addLog("SCAN почато; очікування 2 с")
            try {
                val found = scanner.scan()
                _state.update { it.copy(devices = found, selectedDevice = found.firstOrNull()) }
                addLog("SCAN знайдено ${found.size}: ${found.joinToString { it.name }}")
                _events.send(SmartBlindEvent.ShowMessage("Віртуальний BLE-пристрій знайдено"))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                showTechnicalError("Scan for BLE devices", failure)
            } finally {
                _state.update { it.copy(isScanning = false) }
                scanJob = null
            }
        }
    }

    private fun selectDevice(device: BleDevice) {
        _state.update { it.copy(selectedDevice = device) }
        addLog("SELECT ${device.name} (${device.signalStrengthDbm} dBm)")
    }

    private fun connectSelected() {
        val device = _state.value.selectedDevice
        if (device == null) {
            emitMessage("Спочатку знайдіть та оберіть пристрій")
            return
        }
        viewModelScope.launch {
            runCatching { connector.connect(device) }
                .onFailure { handleBleFailure("CONNECT", it) }
        }
    }

    private fun disconnect() {
        viewModelScope.launch {
            runCatching { connector.disconnect() }
                .onFailure { handleBleFailure("DISCONNECT", it) }
        }
    }

    private fun sendCurrentPosition() {
        val percent = _state.value.position?.openingPercent
        if (percent == null) {
            emitMessage("Дочекайтеся валідного значення сенсора")
            return
        }
        send(BlindCommand.SetOpening(percent))
    }

    private fun send(command: BlindCommand) {
        viewModelScope.launch {
            val packet = command.encode()
            addLog("WRITE $packet")
            runCatching { connector.sendData(packet) }
                .onFailure { handleBleFailure("WRITE", it) }
        }
    }

    private fun readRemoteStatus() {
        viewModelScope.launch {
            addLog("READ ${BlindCommand.ReadStatus.encode()}")
            runCatching { connector.readData() }
                .onSuccess { packet -> addLog("READ_RESULT $packet") }
                .onFailure { handleBleFailure("READ", it) }
        }
    }

    private fun observeBleState() = viewModelScope.launch {
        connector.connectionState.collect { connection ->
            val previous = _state.value.connectionState
            _state.update { it.copy(connectionState = connection) }
            if (connection == BleConnectionState.CONNECTED && previous != connection) {
                lastAutomaticBleOpening = null
                if (_state.value.automaticControlEnabled) {
                    _state.value.actuatorOpeningPercent?.let { opening ->
                        lastAutomaticBleOpening = opening
                        send(BlindCommand.SetOpening(opening))
                    }
                }
            }
            if (connection == BleConnectionState.DISCONNECTED) lastAutomaticBleOpening = null
            if (connection != previous) addLog("STATE $connection")
        }
    }

    private fun observePendingRecords() = viewModelScope.launch {
        repository.observePendingCount().catch { error ->
            showTechnicalError("Observe Room queue", error)
        }.collect { count ->
            _state.update { current ->
                current.copy(
                    pendingRecords = count,
                    cloudSyncStatus = if (
                        count > 0 && current.cloudSyncStatus != CloudSyncStatus.SYNCING
                    ) {
                        CloudSyncStatus.PENDING
                    } else {
                        current.cloudSyncStatus
                    },
                )
            }
        }
    }

    private fun observeNotifications() = viewModelScope.launch {
        connector.notifications.collect { packet -> addLog("NOTIFY $packet") }
    }

    private fun handleBleFailure(operation: String, error: Throwable) {
        if (error is CancellationException) throw error
        addLog("ERROR $operation")
        showTechnicalError("BLE $operation", error)
    }

    private fun showTechnicalError(operation: String, failure: Throwable) {
        logger.error(LOG_TAG, operation, failure)
        emitMessage(UNEXPECTED_ERROR)
    }

    private fun emitMessage(text: String) {
        viewModelScope.launch { _events.send(SmartBlindEvent.ShowMessage(text)) }
    }

    private fun addLog(message: String) {
        val line = "${LocalTime.now().format(TIME_FORMAT)}  $message"
        logger.debug(BLE_LOG_TAG, line)
        _state.update { current ->
            current.copy(terminalLines = (current.terminalLines + line).takeLast(MAX_LOG_LINES))
        }
    }

    companion object {
        private const val LOG_TAG = "SmartBlinds"
        private const val BLE_LOG_TAG = "SmartBlindsBLE"
        private const val MAX_LOG_LINES = 40
        private const val CLOUD_SYNC_INTERVAL_MS = 5_000L
        private const val COMMAND_POLL_INTERVAL_MS = 10_000L
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}
