package com.example.lr_1.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lr_1.domain.BlindStateClass
import com.example.lr_1.domain.SensorClassifier
import com.example.lr_1.domain.SensorFeed
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.domain.SensorRecordingPolicy
import com.example.lr_1.domain.SensorRepository
import com.example.lr_1.domain.SensorSample
import com.example.lr_1.domain.SensorWindowBuffer
import com.example.lr_1.logging.DiagnosticLogger
import com.example.lr_1.logging.UNEXPECTED_ERROR
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SensorViewModel(
    private val repository: SensorRepository,
    private val classifier: SensorClassifier,
    private val sensorFeed: SensorFeed,
    private val logger: DiagnosticLogger,
    private val inferenceDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val buffer = SensorWindowBuffer()
    private val recording = SensorRecordingPolicy()
    private val historyLock = Mutex()
    private val _state = MutableStateFlow(SensorAnalyticsState())
    val state: StateFlow<SensorAnalyticsState> = _state.asStateFlow()

    private val _events = Channel<AnalyticsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var samplesUntilInference = INFERENCE_STRIDE
    private var modelErrorShown = false
    private var databaseErrorShown = false

    init {
        viewModelScope.launch {
            repository.observeLatest(MAX_CHART_POINTS)
                .catch { failure -> showDatabaseError("Read Room history", failure) }
                .collect { records -> _state.update { it.copy(records = records) } }
        }
        viewModelScope.launch {
            sensorFeed.samples.collect(::process)
        }
    }

    fun onAction(action: AnalyticsAction) {
        when (action) {
            AnalyticsAction.ClearHistory -> clearHistory()
        }
    }

    private suspend fun process(sample: SensorSample) {
        buffer.add(sample.raw)
        _state.update { it.copy(windowSamples = buffer.sampleCount) }
        if (buffer.isFull && --samplesUntilInference == 0) {
            samplesUntilInference = INFERENCE_STRIDE
            infer()
        }
        historyLock.withLock {
            val prediction = _state.value.prediction
            if (!recording.shouldRecord(sample, prediction)) return@withLock
            try {
                repository.enqueue(
                    SensorReading(
                        deviceId = "SMART-BLIND-19",
                        timestamp = sample.timestamp,
                        value = sample.sensorValue,
                        type = "incidence_angle",
                        x = sample.raw.x,
                        y = sample.raw.y,
                        z = sample.raw.z,
                        actionTriggered = sample.actionTriggered,
                        stateLabel = prediction?.state?.label,
                        confidence = prediction?.confidence,
                    )
                )
                recording.recordSaved(sample)
                databaseErrorShown = false
                _state.update { it.copy(databaseError = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                showDatabaseError("Store Room reading", failure)
            }
        }
    }

    private fun clearHistory() = viewModelScope.launch {
        historyLock.withLock {
            try {
                repository.clearHistory()
                recording.reset()
                databaseErrorShown = false
                _state.update { it.copy(databaseError = null) }
                _events.trySend(AnalyticsEvent.ShowMessage("Локальну історію очищено"))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                showDatabaseError("Clear Room history", failure)
            }
        }
    }

    private suspend fun infer() {
        try {
            val prediction = withContext(inferenceDispatcher) { classifier.classify(buffer.snapshot()) }
            val anomaly = prediction.state == BlindStateClass.ANOMALY
            sensorFeed.reportAnomaly(anomaly)
            modelErrorShown = false
            _state.update {
                it.copy(
                    modelReady = true,
                    modelError = null,
                    prediction = prediction,
                    recordingIntervalMs = recording.interval(prediction),
                    anomalyDetected = anomaly,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            logger.error(LOG_TAG, "Run TFLite model", failure)
            sensorFeed.reportAnomaly(false)
            _state.update { it.copy(modelReady = false, modelError = UNEXPECTED_ERROR, anomalyDetected = false) }
            if (!modelErrorShown) _events.trySend(AnalyticsEvent.ShowMessage(UNEXPECTED_ERROR))
            modelErrorShown = true
        }
    }

    private fun showDatabaseError(operation: String, failure: Throwable) {
        logger.error(LOG_TAG, operation, failure)
        _state.update { it.copy(databaseError = UNEXPECTED_ERROR) }
        if (!databaseErrorShown) _events.trySend(AnalyticsEvent.ShowMessage(UNEXPECTED_ERROR))
        databaseErrorShown = true
    }

    override fun onCleared() {
        try {
            classifier.close()
        } catch (failure: Exception) {
            logger.error(LOG_TAG, "Close TFLite model", failure)
        }
        super.onCleared()
    }

    private companion object {
        const val MAX_CHART_POINTS = 50
        const val INFERENCE_STRIDE = 5
        const val LOG_TAG = "SmartBlindsAnalytics"
    }
}
