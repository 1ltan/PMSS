package com.example.lr_1.di

import com.example.lr_1.BuildConfig
import com.example.lr_1.data.device.NetworkMonitor
import com.example.lr_1.data.device.SensorReader
import com.example.lr_1.data.device.SmartActuator
import com.example.lr_1.data.device.ble.MockBleConnector
import com.example.lr_1.data.device.ble.MockBleScanner
import com.example.lr_1.data.local.PreferencesAlarmSettings
import com.example.lr_1.data.local.SmartBlindDatabase
import com.example.lr_1.data.ml.BlindStateClassifier
import com.example.lr_1.data.remote.CloudGateway
import com.example.lr_1.data.remote.CloudServiceFactory
import com.example.lr_1.data.remote.FirebaseCloudGateway
import com.example.lr_1.data.remote.RetrofitCloudGateway
import com.example.lr_1.data.repository.RoomSensorRepository
import com.example.lr_1.domain.AlarmSettings
import com.example.lr_1.domain.BleScanner
import com.example.lr_1.domain.BlindActuator
import com.example.lr_1.domain.SensorClassifier
import com.example.lr_1.domain.SensorFeed
import com.example.lr_1.domain.SensorRepository
import com.example.lr_1.domain.SensorSource
import com.example.lr_1.domain.ble.IBleConnector
import com.example.lr_1.presentation.analytics.SensorViewModel
import com.example.lr_1.presentation.monitor.SmartBlindViewModel
import com.example.lr_1.logging.AppLog
import com.example.lr_1.logging.DiagnosticLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { SmartBlindDatabase.getInstance(androidContext()) }
    single { get<SmartBlindDatabase>().sensorRecordDao() }
    single { NetworkMonitor(androidContext()) }
    single<CloudGateway> {
        FirebaseCloudGateway.fromConfig(androidContext()) ?: RetrofitCloudGateway(
            CloudServiceFactory.create(BuildConfig.CLOUD_BASE_URL),
            BuildConfig.CLOUD_UPLOAD_PATH,
            BuildConfig.CLOUD_COMMAND_PATH,
        )
    }
    single<SensorRepository> { RoomSensorRepository(get(), get<NetworkMonitor>()::isOnline, get()) }
    single<AlarmSettings> { PreferencesAlarmSettings(androidContext()) }
    single<BlindActuator> { SmartActuator(androidContext()) }
    single<SensorSource> { SensorReader(androidContext()) }
    single<DiagnosticLogger> { AppLog }
    single<CoroutineDispatcher> { Dispatchers.Default }
    single { SensorFeed() }
    factory<BleScanner> { MockBleScanner() }
    factory<IBleConnector> { MockBleConnector() }
    factory<SensorClassifier> { BlindStateClassifier(androidContext()) }
    viewModelOf(::SmartBlindViewModel)
    viewModelOf(::SensorViewModel)
}
