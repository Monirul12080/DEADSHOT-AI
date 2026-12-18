package com.deadshot.ai.core.audio

import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.KeywordSpotter
import com.k2fsa.sherpa.onnx.KeywordSpotterConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import java.io.Closeable
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Sherpa-ONNX streaming keyword spotter adapter.
 * Model files and keyword file must already be downloaded and SHA-256 verified
 * by the model repository before constructing this class.
 */
class SherpaWakeWordProcessor(
    modelConfig: OnlineModelConfig,
    keywordsFile: String,
    private val wakePhrase: String = "deadshot",
    private val threshold: Float = 0.25f,
    private val onWakeWord: (String) -> Unit,
) : AudioFrameProcessor, Closeable {
    private val closed = AtomicBoolean(false)
    private val spotter = KeywordSpotter(
        config = KeywordSpotterConfig(
            featConfig = FeatureConfig(sampleRate = 16_000, featureDim = 80),
            modelConfig = modelConfig,
            keywordsFile = keywordsFile,
            keywordsThreshold = threshold,
            numThreads = 1,
        )
    )
    private val stream: OnlineStream = spotter.createStream()

    override fun onAudioFrame(samples: FloatArray, sampleRate: Int) {
        if (closed.get() || sampleRate != 16_000 || samples.isEmpty()) return
        stream.acceptWaveform(samples, sampleRate)
        while (spotter.isReady(stream)) {
            spotter.decode(stream)
            val result = spotter.getResult(stream)
            val detected = result.keyword.trim().lowercase()
            if (detected.isNotEmpty() && detected.contains(wakePhrase.lowercase())) {
                onWakeWord(result.keyword)
                spotter.reset(stream)
                break
            }
        }
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            runCatching { stream.release() }
            runCatching { spotter.release() }
        }
    }
}
