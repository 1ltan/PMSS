package com.example.lr_1.domain

private val thresholdInput = Regex("[0-9]{1,2}(?:[.,][0-9]{1,2})?")

fun parseAlarmThreshold(text: String): Float? {
    val normalized = text.trim()
    if (!thresholdInput.matches(normalized)) return null
    return normalized.replace(',', '.').toFloatOrNull()?.takeIf(::isAlarmThreshold)
}

fun isAlarmThreshold(value: Float): Boolean =
    value.isFinite() && value in DecisionEngine.MIN_THRESHOLD..DecisionEngine.MAX_THRESHOLD

interface AlarmSettings {
    fun loadThreshold(): Float
    suspend fun saveThreshold(value: Float)
}
