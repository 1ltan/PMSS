package com.example.lr_1.domain

class AlarmLatch {
    private var triggered = false

    fun update(active: Boolean): Boolean {
        val newlyActive = active && !triggered
        triggered = active
        return newlyActive
    }
}
