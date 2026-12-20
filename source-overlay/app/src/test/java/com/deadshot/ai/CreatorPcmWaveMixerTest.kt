package com.deadshot.ai

import com.deadshot.ai.core.media.CreatorAudioMixTrack
import com.deadshot.ai.core.media.CreatorPcmWaveMixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile

class CreatorPcmWaveMixerTest {
    @get:Rule
    val temporary = TemporaryFolder()
    @Test
    fun mixesTwoPcmTracksAtTimelineOffsetsAndWritesValidWave() {
        val dir = temporary.newFolder("deadshot-mix")
        try {
            val first = File(dir, "narration.wav")
            val second = File(dir, "music.wav")
            val output = File(dir, "mix.wav")
            writeWave(first, ShortArray(2_080) { 8_000 })
            writeWave(second, ShortArray(480) { 4_000 })

            val result = CreatorPcmWaveMixer.mix(
                tracks = listOf(
                    CreatorAudioMixTrack(first, startFrame = 0, gain = 1f),
                    CreatorAudioMixTrack(second, startFrame = 1, gain = 0.5f)
                ),
                output = output,
                frameRateNumerator = 30,
                frameRateDenominator = 1
            )

            assertTrue(output.isFile)
            assertEquals(48_000, result.sampleRate)
            assertEquals(1, result.channels)
            assertEquals(2_080L, result.frames)
            val samples = readSamples(output)
            assertEquals(8_000, samples[0].toInt())
            assertEquals(10_000, samples[1_600].toInt())
            assertEquals(10_000, samples.last().toInt())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun saturatesSummedSamplesWithoutIntegerWraparound() {
        val dir = temporary.newFolder("deadshot-clip")
        try {
            val a = File(dir, "a.wav")
            val b = File(dir, "b.wav")
            val output = File(dir, "mix.wav")
            writeWave(a, ShortArray(64) { 30_000 })
            writeWave(b, ShortArray(64) { 30_000 })

            CreatorPcmWaveMixer.mix(
                listOf(CreatorAudioMixTrack(a), CreatorAudioMixTrack(b)),
                output
            )

            assertTrue(readSamples(output).all { it.toInt() == Short.MAX_VALUE.toInt() })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsMismatchedSampleFormatsAndDoesNotLeavePartialOutput() {
        val dir = temporary.newFolder("deadshot-invalid")
        try {
            val mono = File(dir, "mono.wav")
            val stereo = File(dir, "stereo.wav")
            val output = File(dir, "mix.wav")
            writeWave(mono, ShortArray(64), channels = 1)
            writeWave(stereo, ShortArray(128), channels = 2)

            runCatching {
                CreatorPcmWaveMixer.mix(
                    listOf(CreatorAudioMixTrack(mono), CreatorAudioMixTrack(stereo)),
                    output
                )
            }.onSuccess { throw AssertionError("Mismatched channels should be rejected.") }

            assertTrue(!output.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun writeWave(file: File, samples: ShortArray, channels: Int = 1, sampleRate: Int = 48_000) {
        val dataBytes = samples.size * 2
        RandomAccessFile(file, "rw").use { out ->
            out.writeBytes("RIFF")
            out.writeIntLE(36 + dataBytes)
            out.writeBytes("WAVEfmt ")
            out.writeIntLE(16)
            out.writeShortLE(1)
            out.writeShortLE(channels)
            out.writeIntLE(sampleRate)
            out.writeIntLE(sampleRate * channels * 2)
            out.writeShortLE(channels * 2)
            out.writeShortLE(16)
            out.writeBytes("data")
            out.writeIntLE(dataBytes)
            samples.forEach { out.writeShortLE(it.toInt()) }
        }
    }

    private fun readSamples(file: File): ShortArray {
        RandomAccessFile(file, "r").use { input ->
            input.seek(44)
            val count = ((input.length() - 44) / 2).toInt()
            return ShortArray(count) {
                val lo = input.readUnsignedByte()
                val hi = input.readUnsignedByte()
                ((hi shl 8) or lo).toShort()
            }
        }
    }

    private fun RandomAccessFile.writeIntLE(value: Int) {
        write(value and 0xff); write((value ushr 8) and 0xff)
        write((value ushr 16) and 0xff); write((value ushr 24) and 0xff)
    }
    private fun RandomAccessFile.writeShortLE(value: Int) {
        write(value and 0xff); write((value ushr 8) and 0xff)
    }
}
