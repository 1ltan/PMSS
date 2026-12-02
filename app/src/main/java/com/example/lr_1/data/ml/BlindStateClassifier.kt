package com.example.lr_1.data.ml

import android.content.Context
import com.example.lr_1.domain.Acceleration
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import com.example.lr_1.domain.BlindFeatures
import com.example.lr_1.domain.BlindFeatures.FEATURE_COUNT
import com.example.lr_1.domain.BlindStateClass
import com.example.lr_1.domain.BlindStatePrediction
import com.example.lr_1.domain.SensorClassifier
import org.tensorflow.lite.Interpreter

class BlindStateClassifier(private val context: Context) : SensorClassifier {
    private var interpreter: Interpreter? = null
    private var closed = false

    private fun createInterpreter(): Interpreter {
        val model = Interpreter(loadModelFile(context), Interpreter.Options().setNumThreads(2))
        try {
            validate(model)
        } catch (failure: Throwable) {
            model.close()
            throw failure
        }
        return model
    }

    private fun validate(interpreter: Interpreter) {
        val inputShape = interpreter.getInputTensor(0).shape()
        val outputShape = interpreter.getOutputTensor(0).shape()
        require(inputShape.contentEquals(intArrayOf(1, FEATURE_COUNT))) {
            "Expected model input [1, $FEATURE_COUNT], got ${inputShape.contentToString()}"
        }
        require(outputShape.contentEquals(intArrayOf(1, BlindStateClass.entries.size))) {
            "Expected model output [1, ${BlindStateClass.entries.size}], got ${outputShape.contentToString()}"
        }
    }

    @Synchronized
    override fun classify(window: List<Acceleration>): BlindStatePrediction {
        check(!closed) { "Classifier has been closed" }
        val model = interpreter ?: createInterpreter().also { interpreter = it }
        val features = BlindFeatures.preprocess(window)
        val output = Array(1) { FloatArray(BlindStateClass.entries.size) }
        model.run(arrayOf(features), output)
        val probabilities = output[0]
        val bestIndex = probabilities.indices.maxBy(probabilities::get)
        return BlindStatePrediction(
            state = BlindStateClass.entries[bestIndex],
            confidence = probabilities[bestIndex].coerceIn(0f, 1f),
            probabilities = probabilities.toList(),
        )
    }

    @Synchronized
    override fun close() {
        closed = true
        interpreter?.close()
        interpreter = null
    }

    companion object {
        const val MODEL_FILE = "activity_classifier.tflite"
        private fun loadModelFile(context: Context): MappedByteBuffer {
            val descriptor = context.assets.openFd(MODEL_FILE)
            return descriptor.use {
                FileInputStream(it.fileDescriptor).channel.use { channel ->
                    channel.map(FileChannel.MapMode.READ_ONLY, it.startOffset, it.declaredLength)
                }
            }
        }
    }
}
