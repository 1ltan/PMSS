package com.example.lr_1.data.remote

import com.example.lr_1.domain.RemoteCommand
import com.example.lr_1.domain.SensorReading
import java.util.Locale

data class SensorPayload(
    val deviceId: String,
    val timestamp: Long,
    val value: Float,
    val type: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val actionTriggered: Boolean,
    val stateLabel: String?,
    val confidence: Float?,
)

fun SensorReading.toPayload() = SensorPayload(
    deviceId, timestamp, value, type, x, y, z, actionTriggered, stateLabel, confidence,
)

data class RemoteCommandPayload(
    val id: Int? = null,
    val title: String? = null,
    val completed: Boolean? = null,
    val command: String? = null,
    val openingPercent: Int? = null,
    val actuatorEnabled: Boolean? = null,
)

fun RemoteCommandPayload.toDomainCommand(): RemoteCommand {
    val normalized = command?.trim()?.uppercase(Locale.ROOT)
    val openingFromText = normalized
        ?.takeIf { it.startsWith("SET_OPENING|") }
        ?.substringAfter('|')
        ?.toIntOrNull()
    val opening = (openingPercent ?: openingFromText)?.coerceIn(0, 100)
        ?: when (normalized) {
            "OPEN_BLINDS" -> 100
            "CLOSE_BLINDS" -> 15
            else -> null
        }
    val flashlight = actuatorEnabled ?: when (normalized) {
        "LAMP_ON", "FLASHLIGHT_ON" -> true
        "LAMP_OFF", "FLASHLIGHT_OFF" -> false
        else -> if (opening == null) completed else null
    }
    return RemoteCommand(
        openingPercent = opening,
        flashlightEnabled = flashlight,
        description = normalized ?: title ?: "remote command #${id ?: "?"}",
    )
}
