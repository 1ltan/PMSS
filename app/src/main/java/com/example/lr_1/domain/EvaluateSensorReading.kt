package com.example.lr_1.domain

class EvaluateSensorReading(
    initialThreshold: Float,
) {
    private val filter = GravityFilter()
    private val controller = BlindController()
    private val decisions = DecisionEngine(initialThreshold)

    fun restartSensor() {
        filter.reset()
        controller.reset()
    }

    fun enableAutomaticControl() = decisions.reset()

    fun updateThreshold(value: Float) = decisions.updateThreshold(value)

    operator fun invoke(raw: Acceleration): EvaluatedReading? {
        val angle = filter.update(raw)?.let(BlindController::incidenceAngle) ?: return null
        val position = controller.update(angle)
        return EvaluatedReading(angle, position, decisions.evaluate(angle, position))
    }
}

data class EvaluatedReading(val angle: Float, val position: BlindPosition, val decision: ActuatorDecision)
