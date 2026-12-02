package com.example.lr_1.domain

import com.example.lr_1.domain.ble.BleDevice
import kotlinx.coroutines.flow.Flow

interface SensorSource {
    fun readings(): Flow<Acceleration>
}

class SensorUnavailableException : IllegalStateException("Акселерометр відсутній")
class SensorRegistrationException : IllegalStateException("Не вдалося зареєструвати сенсор")

interface BlindActuator {
    fun triggerVibration(): ActuatorResult
    fun hasFlashlight(): Boolean
    fun hasCameraPermission(): Boolean
    fun setFlashlight(enabled: Boolean): ActuatorResult
}

data class ActuatorResult(
    val hardwareAvailable: Boolean,
    val applied: Boolean,
    val message: String,
)

interface BleScanner {
    suspend fun scan(): List<BleDevice>
}
