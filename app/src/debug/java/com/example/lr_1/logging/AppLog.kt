package com.example.lr_1.logging

import android.util.Log

object AppLog : DiagnosticLogger {
    override fun debug(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun error(tag: String, message: String, failure: Throwable) {
        Log.e(tag, message, failure)
    }
}
