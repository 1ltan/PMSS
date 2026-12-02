package com.example.lr_1.logging

@Suppress("UNUSED_PARAMETER")
object AppLog : DiagnosticLogger {
    override fun debug(tag: String, message: String) = Unit
    override fun error(tag: String, message: String, failure: Throwable) = Unit
}
