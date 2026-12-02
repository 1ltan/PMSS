package com.example.lr_1.logging

interface DiagnosticLogger {
    fun debug(tag: String, message: String)
    fun error(tag: String, message: String, failure: Throwable)
}
