package com.example.lr_1

import com.example.lr_1.domain.Acceleration
import com.example.lr_1.domain.BlindStateClass
import com.example.lr_1.domain.BlindStatePrediction
import com.example.lr_1.domain.SensorRecordingPolicy
import com.example.lr_1.domain.SensorSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorRecordingPolicyTest {
    private val rapid = BlindStatePrediction(BlindStateClass.RAPID_CHANGE, 0.9f, emptyList())

    @Test fun fasterModelStateReducesStorageInterval() {
        val policy = SensorRecordingPolicy()
        assertEquals(1_000L, policy.interval(null))
        assertEquals(250L, policy.interval(rapid))
        assertTrue(policy.shouldRecord(sample(100), null))
        policy.recordSaved(sample(100))
        assertFalse(policy.shouldRecord(sample(349), rapid))
        assertTrue(policy.shouldRecord(sample(350), rapid))
        assertFalse(policy.shouldRecord(sample(1_099), null))
        assertTrue(policy.shouldRecord(sample(1_100), null))
    }

    @Test fun importantChangesAndEventsAreRecordedWithoutWaiting() {
        val policy = SensorRecordingPolicy()
        policy.recordSaved(sample(100))
        assertTrue(policy.shouldRecord(sample(105, angle = 31f), null))
        assertTrue(policy.shouldRecord(sample(105, triggered = true), null))
        assertTrue(policy.shouldRecord(sample(99), null))
        policy.reset()
        assertTrue(policy.shouldRecord(sample(105), null))
    }

    private fun sample(time: Long, angle: Float = 30f, triggered: Boolean = false) =
        SensorSample(time, Acceleration(0f, 0f, 9.8f), angle, triggered)
}
