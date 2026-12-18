package com.deadshot.ai.core.audio

import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Optional Sherpa Silero VAD adapter. Do not enable until the verified model is installed.
 * Emits speech segments; callers should consume them immediately and avoid retaining raw PCM.
 */
class SherpaSileroVadProcessor(
    modelPath: String,
    private val onSpeechSegment: (FloatArray, Int) -> Unit,
) : AudioFrameProcessor, Closeable {
    private val closed = AtomicBoolean(false)
    private val vad = Vad(
        config = VadModelConfig(
            sileroVadModelConfig = SileroVadModelConfig(
                model = modelPath,
                threshold = 0.5f,
                minSilenceDuration = 0.35f,
                minSpeechDuration = 0.25f,
                windowSize = 512,
                maxSpeechDuration = 12.0f,
            ),
            sampleRate = 16_000,
            numThreads = 1,
            provider = "cpu",
            debug = false,
        )
    )

    @Synchronized override fun onAudioFrame(samples: FloatArray, sampleRate: Int) {
        if (closed.get() || sampleRate != 16_000 || samples.isEmpty()) return
        vad.acceptWaveform(samples)
        while (!vad.empty()) {
            val segment = vad.front()
            if (segment.samples.isNotEmpty() && !closed.get()) onSpeechSegment(segment.samples, 16_000)
            vad.pop()
        }
    }

    @Synchronized
    fun reset() {
        if (!closed.get()) runCatching { vad.reset() }
    }

    @Synchronized
    override fun close() {
        if (closed.compareAndSet(false, true)) {
            runCatching { vad.reset() }
            runCatching { vad.release() }
        }
    }
}
