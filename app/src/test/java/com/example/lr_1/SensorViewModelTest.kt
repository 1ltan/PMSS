package com.example.lr_1

import androidx.lifecycle.viewModelScope
import com.example.lr_1.domain.Acceleration
import com.example.lr_1.domain.BlindStateClass
import com.example.lr_1.domain.BlindStatePrediction
import com.example.lr_1.domain.SensorClassifier
import com.example.lr_1.domain.SensorFeed
import com.example.lr_1.domain.SensorReading
import com.example.lr_1.domain.SensorRepository
import com.example.lr_1.domain.SensorSample
import com.example.lr_1.domain.SyncSummary
import com.example.lr_1.logging.DiagnosticLogger
import com.example.lr_1.presentation.analytics.AnalyticsAction
import com.example.lr_1.presentation.analytics.AnalyticsEvent
import com.example.lr_1.presentation.analytics.SensorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SensorViewModelTest {
    @Test fun combinesModelResultWithPersistentHistoryAndClearsIt() = scenario { scope ->
        classifier.prediction = BlindStateClass.RAPID_CHANGE
        supply(25, scope)
        val state = model.state.value
        assertTrue(state.modelReady)
        assertEquals(BlindStateClass.RAPID_CHANGE, state.prediction?.state)
        assertEquals(250L, state.recordingIntervalMs)
        assertEquals(20, state.windowSamples)
        assertTrue(state.records.any { it.stateLabel == BlindStateClass.RAPID_CHANGE.label })
        classifier.prediction = BlindStateClass.ANOMALY
        supply(10, scope, startTime = 30_000L)
        assertTrue(feed.isAnomalyActive)
        assertTrue(model.state.value.anomalyDetected)

        val events = mutableListOf<AnalyticsEvent>()
        scope.backgroundScope.launch { model.events.collect { events += it } }
        model.onAction(AnalyticsAction.ClearHistory)
        scope.runCurrent()
        assertTrue(model.state.value.records.isEmpty())
        assertEquals(AnalyticsEvent.ShowMessage("Локальну історію очищено"), events.last())
    }

    @Test fun databaseAndInferenceErrorsKeepOriginalStackTraceAndCanRecover() = scenario { scope ->
        val failure = IllegalStateException("technical error")
        classifier.failure = failure
        repository.failure = failure
        val events = mutableListOf<AnalyticsEvent>()
        scope.backgroundScope.launch { model.events.collect { events += it } }
        supply(25, scope)
        assertFalse(model.state.value.modelReady)
        assertEquals("Something went wrong", model.state.value.modelError)
        assertEquals("Something went wrong", model.state.value.databaseError)
        assertTrue(logger.errors.isNotEmpty())
        assertTrue(logger.errors.all { error ->
            generateSequence(error) { it.cause }.any { it === failure }
        })
        assertTrue(events.isNotEmpty())
        assertTrue(events.all { it == AnalyticsEvent.ShowMessage("Something went wrong") })
        model.onAction(AnalyticsAction.ClearHistory)
        scope.runCurrent()
        assertSame(failure, logger.errors.last())

        classifier.failure = null
        repository.failure = null
        supply(6, scope, startTime = 30_000L)
        assertTrue(model.state.value.modelReady)
        assertNull(model.state.value.modelError)
        assertNull(model.state.value.databaseError)
        assertTrue(model.state.value.records.isNotEmpty())
    }

    private fun scenario(block: suspend Fixture.(TestScope) -> Unit) = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val fixture = Fixture(dispatcher)
        try {
            runCurrent()
            fixture.block(this)
        } finally {
            fixture.model.viewModelScope.cancel()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    private class Fixture(dispatcher: kotlinx.coroutines.CoroutineDispatcher) {
        val feed = SensorFeed()
        val repository = TestRepository()
        val classifier = TestClassifier()
        val logger = TestLogger()
        val model = SensorViewModel(repository, classifier, feed, logger, dispatcher)

        fun supply(count: Int, scope: TestScope, startTime: Long = 0L) {
            repeat(count) { index ->
                feed.post(SensorSample(startTime + index * 1_000L, Acceleration(0f, 0f, 9.8f), 40f, false))
                scope.runCurrent()
            }
        }
    }

    private class TestClassifier : SensorClassifier {
        var prediction = BlindStateClass.STABLE
        var failure: Throwable? = null

        override fun classify(window: List<Acceleration>): BlindStatePrediction {
            failure?.let { throw it }
            return BlindStatePrediction(prediction, 0.95f, listOf(0.95f, 0.05f, 0f, 0f))
        }

        override fun close() = Unit
    }

    private class TestRepository : SensorRepository {
        private val readings = MutableStateFlow(emptyList<SensorReading>())
        var failure: Throwable? = null

        override fun observeLatest(limit: Int) = readings
        override fun observePendingCount() = flowOf(0)
        override suspend fun enqueue(reading: SensorReading): Long {
            failure?.let { throw it }
            val id = readings.value.size + 1L
            readings.value = readings.value + reading.copy(id = id)
            return id
        }
        override suspend fun syncPending() = Result.success(SyncSummary(0, 0))
        override suspend fun readRemoteCommand() = Result.success(null)
        override suspend fun clearHistory() {
            failure?.let { throw it }
            readings.value = emptyList()
        }
    }

    private class TestLogger : DiagnosticLogger {
        val errors = mutableListOf<Throwable>()
        override fun debug(tag: String, message: String) = Unit
        override fun error(tag: String, message: String, failure: Throwable) {
            errors += failure
        }
    }
}
