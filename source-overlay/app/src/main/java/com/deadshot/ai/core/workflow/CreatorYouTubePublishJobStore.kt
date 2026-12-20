package com.deadshot.ai.core.workflow

import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

enum class CreatorYouTubeJobState { DRAFT, APPROVED, UPLOAD_PENDING, UPLOADED_PRIVATE, PUBLISHED, FAILED }

data class CreatorYouTubePublishJob(
    val id: String,
    val projectId: String,
    val videoPath: String,
    val videoSha256: String,
    val metadataSha256: String,
    val visibility: CreatorYouTubeVisibility,
    val approval: CreatorYouTubePublishApproval? = null,
    val state: CreatorYouTubeJobState = CreatorYouTubeJobState.DRAFT,
    val youtubeVideoId: String? = null,
    val attempts: Int = 0,
    val lastError: String? = null,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

/** Encrypted local journal for resumable upload state; OAuth tokens are never stored here. */
class CreatorYouTubePublishJobStore(root: File, private val protector: CreatorProjectDataProtector) {
    private val directory = File(root, "youtube-publish-jobs")
    init { if (!directory.exists() && !directory.mkdirs()) throw IOException("Cannot create YouTube job journal.") }

    @Synchronized fun saveDraft(job: CreatorYouTubePublishJob): CreatorYouTubePublishJob {
        validateId(job.id); validateId(job.projectId)
        require(job.videoPath.isNotBlank() && job.videoSha256.matches(Regex("[a-fA-F0-9]{64}")))
        require(job.metadataSha256.matches(Regex("[a-fA-F0-9]{64}")))
        val saved = job.copy(approval = null, state = CreatorYouTubeJobState.DRAFT,
            youtubeVideoId = null, attempts = 0, lastError = null, updatedAtEpochMillis = System.currentTimeMillis())
        write(saved); return saved
    }

    @Synchronized fun approve(id: String, receipt: CreatorYouTubePublishApproval): CreatorYouTubePublishJob {
        val job = get(id) ?: throw IOException("Publish job not found.")
        require(receipt.matches(job.videoSha256, job.metadataSha256, job.visibility)) { "Approval does not match exact content and visibility." }
        require(receipt.approvedAtEpochMillis in 1L..(System.currentTimeMillis() + 60_000L))
        return job.copy(approval = receipt, state = CreatorYouTubeJobState.APPROVED,
            updatedAtEpochMillis = System.currentTimeMillis()).also(::write)
    }

    @Synchronized fun beginUpload(id: String): CreatorYouTubePublishJob {
        val job = get(id) ?: throw IOException("Publish job not found.")
        require(job.state == CreatorYouTubeJobState.APPROVED || job.state == CreatorYouTubeJobState.FAILED)
        val receipt = job.approval ?: throw IllegalStateException("Owner approval required.")
        require(receipt.matches(job.videoSha256, job.metadataSha256, job.visibility)) { "Approval is stale." }
        return job.copy(state = CreatorYouTubeJobState.UPLOAD_PENDING, attempts = job.attempts + 1,
            lastError = null, updatedAtEpochMillis = System.currentTimeMillis()).also(::write)
    }

    @Synchronized fun markUploadedPrivate(id: String, videoId: String): CreatorYouTubePublishJob {
        val job = get(id) ?: throw IOException("Publish job not found.")
        require(job.state == CreatorYouTubeJobState.UPLOAD_PENDING && videoId.isNotBlank())
        return job.copy(state = CreatorYouTubeJobState.UPLOADED_PRIVATE, youtubeVideoId = videoId,
            updatedAtEpochMillis = System.currentTimeMillis()).also(::write)
    }

    @Synchronized fun markFailed(id: String, reason: String): CreatorYouTubePublishJob {
        require(reason.isNotBlank())
        val job = get(id) ?: throw IOException("Publish job not found.")
        return job.copy(state = CreatorYouTubeJobState.FAILED, lastError = reason.take(1_000),
            updatedAtEpochMillis = System.currentTimeMillis()).also(::write)
    }

    @Synchronized fun get(id: String): CreatorYouTubePublishJob? = runCatching {
        validateId(id)
        val file = File(directory, id + ".json")
        if (!file.isFile || file.length() > 256_000L) return null
        val clear = protector.decrypt(file.readBytes())
        val json = JSONObject(String(clear, Charsets.UTF_8))
        val a = json.optJSONObject("approval")
        CreatorYouTubePublishJob(
            json.getString("id"), json.getString("project"), json.getString("path"),
            json.getString("video_hash"), json.getString("metadata_hash"),
            CreatorYouTubeVisibility.valueOf(json.getString("visibility")),
            a?.let { CreatorYouTubePublishApproval(it.getString("video"), it.getString("metadata"),
                CreatorYouTubeVisibility.valueOf(it.getString("visibility")), it.getLong("at"), it.getBoolean("confirmed")) },
            CreatorYouTubeJobState.valueOf(json.getString("state")),
            if (json.isNull("youtube_id")) null else json.getString("youtube_id"),
            json.optInt("attempts"), if (json.isNull("error")) null else json.getString("error"),
            json.getLong("updated")
        )
    }.getOrNull()

    @Synchronized fun list(): List<CreatorYouTubePublishJob> =
        directory.listFiles().orEmpty().filter { it.extension == "json" }.mapNotNull { get(it.nameWithoutExtension) }
            .sortedByDescending { it.updatedAtEpochMillis }

    private fun write(job: CreatorYouTubePublishJob) {
        val target = File(directory, job.id + ".json")
        val temp = File.createTempFile(".publish-", ".tmp", directory)
        try {
            FileOutputStream(temp).use { it.write(protector.encrypt(JSONObject()
                .put("id", job.id).put("project", job.projectId).put("path", job.videoPath)
                .put("video_hash", job.videoSha256).put("metadata_hash", job.metadataSha256)
                .put("visibility", job.visibility.name).put("state", job.state.name)
                .put("approval", job.approval?.let { a -> JSONObject().put("video", a.videoSha256)
                    .put("metadata", a.metadataSha256).put("visibility", a.visibility.name)
                    .put("at", a.approvedAtEpochMillis).put("confirmed", a.ownerConfirmed) } ?: JSONObject.NULL)
                .put("youtube_id", job.youtubeVideoId ?: JSONObject.NULL).put("attempts", job.attempts)
                .put("error", job.lastError ?: JSONObject.NULL).put("updated", job.updatedAtEpochMillis)
                .toString().toByteArray(Charsets.UTF_8))); it.fd.sync() }
            try { Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }
            catch (_: Exception) { Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING) }
        } finally { if (temp.exists()) temp.delete() }
    }

    private fun validateId(id: String) { require(id.matches(Regex("[A-Za-z0-9._-]{4,64}"))) { "Invalid job/project ID." } }
}
