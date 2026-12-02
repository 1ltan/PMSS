package com.example.lr_1.data.local

import android.content.Context
import com.example.lr_1.domain.AlarmSettings
import com.example.lr_1.domain.BlindController
import com.example.lr_1.domain.isAlarmThreshold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PreferencesAlarmSettings(context: Context) : AlarmSettings {
    private val preferences = context.getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)

    override fun loadThreshold(): Float =
        preferences.getFloat("threshold", BlindController.UPPER_THRESHOLD)
            .takeIf(::isAlarmThreshold) ?: BlindController.UPPER_THRESHOLD

    override suspend fun saveThreshold(value: Float) = withContext(Dispatchers.IO) {
        require(isAlarmThreshold(value))
        check(preferences.edit().putFloat("threshold", value).commit()) { "Alarm preference write failed" }
    }
}
