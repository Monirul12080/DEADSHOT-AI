package com.deadshot.ai.core.media

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class CreatorMediaQaIssue(val code: String, val message: String)
data class CreatorIndependentMediaQaReceipt(
    val file: File,
    val sha256: String,
    val passed: Boolean,
    val checks: List<String>,
    val issues: List<CreatorMediaQaIssue>
)

/** Re-opens and re-probes the committed MP4 independently of the encoder's self-report. */
class CreatorIndependentMediaQa(
    private val mediaProbe: CreatorVideoMediaProbe = AndroidCreatorVideoMediaProbe()
) {
    fun inspect(
        project: CreatorTimelineProject,
        trust: CreatorTimelineTrustContext,
        export: CreatorMp4ExportResult
    ): CreatorIndependentMediaQaReceipt {
        val checks = mutableListOf<String>()
        val issues = mutableListOf<CreatorMediaQaIssue>()
        fun check(condition: Boolean, code: String, message: String, passed: String) {
            if (condition) checks += passed else issues += CreatorMediaQaIssue(code, message)
        }
        val file = export.file
        check(file.isFile && file.canRead() && file.length() > 1_024L, "FILE_MISSING", "Final MP4 is missing, unreadable or too small.", "Final file exists and is readable")
        if (!file.isFile || !file.canRead()) return CreatorIndependentMediaQaReceipt(file, "", false, checks, issues)
        val actualHash = sha256(file)
        check(actualHash.equals(export.sha256, ignoreCase = true), "HASH_MISMATCH", "Committed MP4 checksum differs from export receipt.", "Final MP4 SHA-256 matches export receipt")
        check(file.length() == export.sizeBytes, "SIZE_MISMATCH", "Committed MP4 size differs from export receipt.", "Final MP4 size matches export receipt")
        val timeline = CreatorTimelineValidator.validate(project, trust)
        check(timeline.mayRenderFinal, "TIMELINE_NOT_CLEARED", "Timeline still has blockers or warnings.", "Timeline trust and structural gates pass")
        val facts = try { mediaProbe.inspect(file) } catch (error: Exception) {
            issues += CreatorMediaQaIssue("MP4_PROBE_FAILED", error.message ?: "Independent MP4 probe failed.")
            return CreatorIndependentMediaQaReceipt(file, actualHash, false, checks, issues)
        }
        check(facts.videoMime == "video/avc" || facts.videoMime == "video/h264", "VIDEO_CODEC", "Independent probe did not find H.264/AVC video.", "H.264/AVC video track confirmed")
        check(facts.audioMime == "audio/mp4a-latm", "AUDIO_CODEC", "Independent probe did not find AAC audio.", "AAC audio track confirmed")
        check(facts.width == export.width && facts.height == export.height && maxOf(facts.width, facts.height) <= 2_560 && minOf(facts.width, facts.height) <= 1_440, "DIMENSIONS", "Independent MP4 dimensions differ from receipt or exceed the 2K ceiling.", "MP4 dimensions match receipt and stay within 2K ceiling")
        check(kotlin.math.abs(facts.durationMillis - export.durationMillis) <= 100L, "DURATION", "Independent MP4 duration differs from export receipt.", "MP4 duration independently confirmed")
        check(facts.frameRate == export.frameRate, "FRAME_RATE", "Independent MP4 frame rate differs from export receipt.", "MP4 frame rate independently confirmed")
        check(facts.audioSampleRate == 48_000 && facts.audioChannelCount == 2, "AUDIO_FORMAT", "MP4 audio is not 48 kHz stereo.", "MP4 audio confirmed as 48 kHz stereo")
        check(export.audioClippedSamples == 0L && export.audioPeakDbfs <= -0.8f, "AUDIO_PEAK", "Audio receipt reports clipping or peak above the safe ceiling.", "Audio peak/clipping receipt passes")
        check(export.audioRmsDbfs.isFinite() || export.audioRmsDbfs == Float.NEGATIVE_INFINITY, "AUDIO_RMS", "Audio RMS measurement is invalid.", "Audio RMS measurement is valid")
        return CreatorIndependentMediaQaReceipt(file, actualHash, issues.isEmpty(), checks, issues)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) { val count = input.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
