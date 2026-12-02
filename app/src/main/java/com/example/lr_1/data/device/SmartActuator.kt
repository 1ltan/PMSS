package com.example.lr_1.data.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.example.lr_1.domain.ActuatorResult
import com.example.lr_1.domain.BlindActuator
import com.example.lr_1.logging.AppLog
import com.example.lr_1.logging.UNEXPECTED_ERROR

class SmartActuator(context: Context) : BlindActuator {
    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(CameraManager::class.java)
    private val vibratorManager = appContext.getSystemService(VibratorManager::class.java)

    override fun triggerVibration(): ActuatorResult = try {
        val vibrator = vibratorManager.defaultVibrator
        if (!vibrator.hasVibrator()) {
            ActuatorResult(false, false, "Вібратор недоступний на цьому пристрої")
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(250L, VibrationEffect.DEFAULT_AMPLITUDE))
            ActuatorResult(true, true, "Вібровідгук активовано")
        }
    } catch (failure: Exception) {
        actuatorFailure("Activate vibration", failure)
    }

    override fun hasFlashlight(): Boolean = try {
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH) &&
            findFlashCameraId() != null
    } catch (failure: Exception) {
        AppLog.error(LOG_TAG, "Detect camera flash", failure)
        false
    }

    override fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    override fun setFlashlight(enabled: Boolean): ActuatorResult = try {
        val cameraId = findFlashCameraId()
        if (cameraId == null) {
            ActuatorResult(false, false, "Ліхтарик недоступний; команда відтворена у UI")
        } else {
            cameraManager.setTorchMode(cameraId, enabled)
            ActuatorResult(true, true, if (enabled) "Ліхтарик увімкнено" else "Ліхтарик вимкнено")
        }
    } catch (failure: Exception) {
        actuatorFailure("Set camera flash", failure)
    }

    private fun findFlashCameraId(): String? = cameraManager.cameraIdList.firstOrNull { id ->
        cameraManager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    }

    private fun actuatorFailure(operation: String, failure: Exception): ActuatorResult {
        AppLog.error(LOG_TAG, operation, failure)
        return ActuatorResult(true, false, UNEXPECTED_ERROR)
    }

    private companion object {
        const val LOG_TAG = "SmartBlindsActuator"
    }
}
