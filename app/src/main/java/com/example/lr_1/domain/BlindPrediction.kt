package com.example.lr_1.domain

enum class BlindStateClass(val label: String) {
    STABLE("Стабільний стан"),
    GRADUAL_CHANGE("Плавна зміна"),
    RAPID_CHANGE("Швидка зміна"),
    ANOMALY("Аномалія сенсора"),
}

data class BlindStatePrediction(
    val state: BlindStateClass,
    val confidence: Float,
    val probabilities: List<Float>,
)

interface SensorClassifier : AutoCloseable {
    fun classify(window: List<Acceleration>): BlindStatePrediction
}
