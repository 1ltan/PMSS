package com.example.lr_1.domain

import kotlin.math.abs
import kotlin.math.sqrt

object BlindFeatures {
    const val FEATURE_COUNT = SensorWindowBuffer.WINDOW_SIZE * 2
    private const val STANDARD_GRAVITY = 9.80665f

    fun preprocess(window: List<Acceleration>): FloatArray {
        require(window.size == SensorWindowBuffer.WINDOW_SIZE)
        val magnitudes = window.map { sample ->
            sqrt(sample.x * sample.x + sample.y * sample.y + sample.z * sample.z)
        }
        return FloatArray(FEATURE_COUNT).also { features ->
            magnitudes.forEachIndexed { index, magnitude ->
                features[index] = (abs(magnitude - STANDARD_GRAVITY) / STANDARD_GRAVITY)
                    .coerceIn(0f, 3f)
                val sample = window[index]
                val previous = window.getOrElse(index - 1) { sample }
                val dx = sample.x - previous.x
                val dy = sample.y - previous.y
                val dz = sample.z - previous.z
                features[SensorWindowBuffer.WINDOW_SIZE + index] =
                    (sqrt(dx * dx + dy * dy + dz * dz) / STANDARD_GRAVITY).coerceIn(0f, 3f)
            }
        }
    }
}
