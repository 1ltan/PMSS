package com.example.lr_1

import android.app.Application
import com.example.lr_1.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SmartBlindApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SmartBlindApplication)
            modules(appModule)
        }
    }
}
