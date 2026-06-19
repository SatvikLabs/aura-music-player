package com.example

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object WidgetRotationTracker {
    private val _angle = MutableStateFlow(0f)
    val angle = _angle.asStateFlow()
    private var lastTime: Long = 0L
    private var lastTrackId: Int? = null

    fun updateAngle(currentTime: Long): Float {
        if (lastTime == 0L) {
            lastTime = currentTime
        }
        val elapsed = currentTime - lastTime
        lastTime = currentTime
        
        // 1 full spin (360 degrees) every 6 seconds (6000ms) = 0.06f degrees per ms
        val delta = elapsed * 0.06f
        val newAngle = (_angle.value + delta) % 360f
        _angle.value = newAngle
        return newAngle
    }

    fun reset() {
        _angle.value = 0f
        lastTime = 0L
        lastTrackId = null
    }
}
