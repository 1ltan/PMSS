package com.example.lr_1

import com.example.lr_1.domain.Acceleration
import com.example.lr_1.domain.AlarmLatch
import com.example.lr_1.domain.BlindPosition
import com.example.lr_1.domain.DecisionEngine
import com.example.lr_1.domain.EvaluateSensorReading
import com.example.lr_1.domain.parseAlarmThreshold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmThresholdTest {
    @Test fun acceptsLimitsAndBothDecimalSeparators() {
        assertEquals(5f, parseAlarmThreshold("5"))
        assertEquals(85f, parseAlarmThreshold("85.00"))
        assertEquals(62.5f, parseAlarmThreshold(" 62,5 "))
    }

    @Test fun rejectsInvalidOrUnrepresentableInputs() {
        val invalid = listOf("", "abc", "NaN", "Infinity", "4.99", "85.01", "-8", "6e1", "60.000", "60,1.2", "7 ".repeat(100))
        invalid.forEach { assertNull(it, parseAlarmThreshold(it)) }
    }

    @Test fun editsDoNotRearmAnAlreadyActiveAlarm() {
        val engine = DecisionEngine()
        assertTrue(engine.evaluate(72f, BlindPosition.OPEN).triggerHapticFeedback)
        engine.updateThreshold(65f)
        assertFalse(engine.evaluate(72f, BlindPosition.OPEN).triggerHapticFeedback)
        engine.updateThreshold(80f)
        assertFalse(engine.evaluate(72f, BlindPosition.OPEN).isCritical)
        assertTrue(engine.evaluate(82f, BlindPosition.OPEN).triggerHapticFeedback)
    }

    @Test fun sensorRestartPreservesActiveAlarmButResetsFilter() {
        val process = EvaluateSensorReading(60f)
        val tilted = Acceleration(9.8f, 0f, 0f)
        assertNull(process(Acceleration(Float.NaN, 0f, 0f)))
        assertTrue(process(tilted)!!.decision.triggerHapticFeedback)
        process.restartSensor()
        assertFalse(process(tilted)!!.decision.triggerHapticFeedback)
        process.enableAutomaticControl()
        assertTrue(process(tilted)!!.decision.triggerHapticFeedback)
        process.updateThreshold(85f)
        process.restartSensor()
        assertFalse(process(Acceleration(0f, 0f, 9.8f))!!.decision.isCritical)
    }

    @Test fun eitherAlarmSourceCanTriggerOnlyOneTransition() {
        val latch = AlarmLatch()
        assertFalse(latch.update(false))
        assertTrue(latch.update(true))
        assertFalse(latch.update(true))
        assertFalse(latch.update(false))
        assertTrue(latch.update(true))
    }
}
