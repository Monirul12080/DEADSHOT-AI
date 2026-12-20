package com.deadshot.ai.core.media

import java.io.File
import java.io.RandomAccessFile
import kotlin.math.roundToInt

/**
 * One PCM WAV track placed on the project timeline. gain is linear (1.0 = unchanged).
 * Input files must be uncompressed 16-bit little-endian PCM WAV with identical sample format.
 */
data class CreatorAudioMixTrack(
    val file: File,
    val startFrame: Long = 0L,
    val gain: Float = 1f
)

data class CreatorAudioMixResult(
    val output: File,
    val sampleRate: Int,
    val channels: Int,
    val frames: Long,
    val durationMillis: Long,
    val peak: Float
)

/**
 * Bounded-memory PCM mixer for locally generated narration/music/ambience/SFX WAV files.
 * It sums aligned tracks, applies per-track linear gain and saturates to signed 16-bit PCM.
 * This is a deterministic base mixer, not a loudness-normalization or mastering processor.
 */
object CreatorPcmWaveMixer {
    private const val PCM_FORMAT = 1
    private const val BITS_PER_SAMPLE = 16
    private const val BLOCK_FRAMES = 4_096

    private data class WaveInfo(
        val file: File,
        val dataOffset: Long,
        val dataBytes: Long,
        val sampleRate: Int,
        val channels: Int,
        val frameCount: Long
    )

    fun mix(
        tracks: List<CreatorAudioMixTrack>,
        output: File,
        frameRateNumerator: Int = 30,
        frameRateDenominator: Int = 1,
        projectDurationFrames: Long? = null
    ): CreatorAudioMixResult {
        require(tracks.isNotEmpty()) { "At least one audio track is required." }
        require(frameRateNumerator > 0 && frameRateDenominator > 0) {
            "Project frame rate must be a positive rational value."
        }
        require(tracks.all { it.startFrame >= 0L && it.gain.isFinite() && it.gain >= 0f && it.gain <= 4f }) {
            "Audio track offsets and gains are outside the supported range."
        }
        require(tracks.all { it.file.isFile && it.file.canRead() }) { "Every audio source must be a readable local file." }

        val opened = mutableListOf<RandomAccessFile>()
        val temporary = File(output.parentFile ?: output.absoluteFile.parentFile, ".${output.name}.mixing")
        try {
            val infos = tracks.map { track ->
                val info = inspect(track.file)
                require(info.sampleRate in 8_000..192_000) { "Unsupported WAV sample rate." }
                require(info.channels in 1..2) { "Only mono and stereo WAV sources are supported." }
                info
            }
            val first = infos.first()
            require(infos.all { it.sampleRate == first.sampleRate && it.channels == first.channels }) {
                "All WAV sources must use the same sample rate and channel count."
            }
            val samplesPerFrame = first.channels.toLong()
            val sampleRate = first.sampleRate.toLong()
            val fpsNumerator = frameRateNumerator.toLong()
            val fpsDenominator = frameRateDenominator.toLong()
            val placements = tracks.zip(infos).map { (track, info) ->
                val startSample = track.startFrame * sampleRate * fpsDenominator / fpsNumerator
                val endSample = startSample + info.frameCount
                Triple(startSample, endSample, track.gain)
            }
            val naturalFrames = placements.maxOf { it.second }
            val requestedFrames = projectDurationFrames?.let {
                require(it > 0L) { "Project duration must be positive." }
                it * sampleRate * fpsDenominator / fpsNumerator
            }
            val totalFrames = requestedFrames ?: naturalFrames
            require(totalFrames > 0L && placements.all { it.first <= totalFrames }) {
                "Audio output duration is invalid or shorter than a track start."
            }
            require(placements.all { it.second <= totalFrames }) {
                "An audio track extends beyond the requested project duration."
            }
            val dataBytes = totalFrames * samplesPerFrame * 2L
            require(dataBytes <= 0xFFFF_FFFFL - 36L) { "WAV output exceeds the RIFF 4 GiB limit." }
            output.parentFile?.let { require(it.exists() || it.mkdirs()) { "Could not create audio output directory." } }
            require(!output.exists()) { "Output file already exists; choose a new render path." }
            if (temporary.exists()) temporary.delete()

            val readers = infos.map { info -> RandomAccessFile(info.file, "r").also(opened::add) }
            val writer = RandomAccessFile(temporary, "rw")
            writer.use { out ->
                writeHeader(out, first.sampleRate, first.channels, dataBytes)
                val maxSamples = BLOCK_FRAMES * first.channels
                val mix = DoubleArray(maxSamples)
                val buffers = infos.map { ByteArray(maxSamples * 2) }
                var frameCursor = 0L
                var peak = 0.0
                while (frameCursor < totalFrames) {
                    val blockFrames = minOf(BLOCK_FRAMES.toLong(), totalFrames - frameCursor).toInt()
                    val sampleCount = blockFrames * first.channels
                    java.util.Arrays.fill(mix, 0, sampleCount, 0.0)
                    infos.indices.forEach { index ->
                        val placement = placements[index]
                        val overlapStart = maxOf(frameCursor, placement.first)
                        val overlapEnd = minOf(frameCursor + blockFrames, placement.second)
                        if (overlapEnd > overlapStart) {
                            val overlapFrames = (overlapEnd - overlapStart).toInt()
                            val destinationSampleOffset = ((overlapStart - frameCursor) * samplesPerFrame).toInt()
                            val sourceSampleOffset = ((overlapStart - placement.first) * samplesPerFrame).toInt()
                            val samples = overlapFrames * first.channels
                            val bytes = samples * 2
                            val buffer = buffers[index]
                            readers[index].seek(infos[index].dataOffset + sourceSampleOffset * 2L)
                            readers[index].readFully(buffer, 0, bytes)
                            var cursor = 0
                            while (cursor < samples) {
                                val lo = buffer[cursor * 2].toInt() and 0xff
                                val hi = buffer[cursor * 2 + 1].toInt()
                                val value = ((hi shl 8) or lo).toShort().toInt()
                                mix[destinationSampleOffset + cursor] += value * placement.third
                                cursor++
                            }
                        }
                    }
                    val outputBytes = ByteArray(sampleCount * 2)
                    for (i in 0 until sampleCount) {
                        val value = mix[i].roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        peak = maxOf(peak, kotlin.math.abs(value.toDouble()) / Short.MAX_VALUE.toDouble())
                        outputBytes[i * 2] = (value and 0xff).toByte()
                        outputBytes[i * 2 + 1] = ((value shr 8) and 0xff).toByte()
                    }
                    out.write(outputBytes)
                    frameCursor += blockFrames
                }
                out.fd.sync()
                val durationMillis = totalFrames * 1_000L / first.sampleRate
                if (!temporary.renameTo(output)) throw IllegalStateException("Could not commit mixed WAV output.")
                return CreatorAudioMixResult(output, first.sampleRate, first.channels, totalFrames, durationMillis, peak.toFloat())
            }
        } finally {
            opened.forEach { runCatching { it.close() } }
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun inspect(file: File): WaveInfo {
        RandomAccessFile(file, "r").use { input ->
            require(input.length() >= 44L) { "WAV file is truncated." }
            require(readAscii(input, 4) == "RIFF") { "Only RIFF/WAVE files are supported." }
            input.readIntLE()
            require(readAscii(input, 4) == "WAVE") { "Invalid WAV signature." }
            var sampleRate = 0
            var channels = 0
            var bits = 0
            var format = 0
            var dataOffset = -1L
            var dataBytes = -1L
            while (input.filePointer + 8L <= input.length()) {
                val id = readAscii(input, 4)
                val size = input.readUnsignedIntLE()
                val body = input.filePointer
                require(size <= input.length() - body) { "WAV chunk exceeds file bounds." }
                when (id) {
                    "fmt " -> {
                        require(size >= 16L) { "WAV format chunk is incomplete." }
                        format = input.readUnsignedShortLE()
                        channels = input.readUnsignedShortLE()
                        sampleRate = input.readIntLE()
                        input.readUnsignedIntLE()
                        input.readUnsignedShortLE()
                        bits = input.readUnsignedShortLE()
                    }
                    "data" -> {
                        dataOffset = body
                        dataBytes = size
                    }
                }
                input.seek(body + size + (size and 1L))
                if (dataOffset >= 0L && format != 0) break
            }
            require(format == PCM_FORMAT && bits == BITS_PER_SAMPLE) {
                "Only uncompressed 16-bit PCM WAV is supported."
            }
            require(sampleRate > 0 && channels in 1..2 && dataOffset >= 0L && dataBytes >= 0L) {
                "WAV format or data chunk is missing."
            }
            val bytesPerFrame = channels * 2L
            require(dataBytes % bytesPerFrame == 0L) { "WAV data is not aligned to complete PCM frames." }
            return WaveInfo(file, dataOffset, dataBytes, sampleRate, channels, dataBytes / bytesPerFrame)
        }
    }

    private fun writeHeader(out: RandomAccessFile, sampleRate: Int, channels: Int, dataBytes: Long) {
        out.setLength(0L)
        out.writeAscii("RIFF")
        out.writeIntLE((36L + dataBytes).toInt())
        out.writeAscii("WAVE")
        out.writeAscii("fmt ")
        out.writeIntLE(16)
        out.writeShortLE(PCM_FORMAT)
        out.writeShortLE(channels)
        out.writeIntLE(sampleRate)
        out.writeIntLE(sampleRate * channels * 2)
        out.writeShortLE(channels * 2)
        out.writeShortLE(BITS_PER_SAMPLE)
        out.writeAscii("data")
        out.writeIntLE(dataBytes.toInt())
    }

    private fun readAscii(input: RandomAccessFile, count: Int): String {
        val bytes = ByteArray(count)
        input.readFully(bytes)
        return String(bytes, Charsets.US_ASCII)
    }

    private fun RandomAccessFile.readIntLE(): Int {
        val b0 = readUnsignedByte()
        val b1 = readUnsignedByte()
        val b2 = readUnsignedByte()
        val b3 = readUnsignedByte()
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    private fun RandomAccessFile.readUnsignedIntLE(): Long = readIntLE().toLong() and 0xffff_ffffL
    private fun RandomAccessFile.readUnsignedShortLE(): Int = readUnsignedByte() or (readUnsignedByte() shl 8)

    private fun RandomAccessFile.writeAscii(value: String) = write(value.toByteArray(Charsets.US_ASCII))
    private fun RandomAccessFile.writeIntLE(value: Int) {
        write(value and 0xff); write((value ushr 8) and 0xff)
        write((value ushr 16) and 0xff); write((value ushr 24) and 0xff)
    }
    private fun RandomAccessFile.writeShortLE(value: Int) {
        write(value and 0xff); write((value ushr 8) and 0xff)
    }
}
