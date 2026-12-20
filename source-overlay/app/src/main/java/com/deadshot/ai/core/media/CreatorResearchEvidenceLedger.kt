package com.deadshot.ai.core.media

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

enum class CreatorClaimReviewStatus { PENDING, VERIFIED, REJECTED, NEEDS_MORE_SOURCES }

data class CreatorResearchEvidence(
    val claimId: String,
    val claimText: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val supportingExcerpt: String,
    val publishedDate: String?,
    val reviewedBy: String?,
    val reviewedAtEpochMillis: Long?,
    val status: CreatorClaimReviewStatus
)

/**
 * Durable per-project evidence ledger. A claim is trusted only after a non-empty source URL,
 * supporting excerpt and explicit reviewer identity are recorded. This is an audit gate,
 * not an automated truth detector or an assertion that a source is authoritative.
 */
class CreatorResearchEvidenceLedger(private val projectDirectory: File) {
    private val root = File(projectDirectory, "research-evidence")

    @Synchronized
    fun savePending(claimId: String, claimText: String, sourceTitle: String, sourceUrl: String, excerpt: String, publishedDate: String? = null): CreatorResearchEvidence {
        validateId(claimId)
        require(claimText.isNotBlank() && sourceTitle.isNotBlank())
        require(sourceUrl.startsWith("https://") || sourceUrl.startsWith("http://")) { "Evidence source must be an explicit HTTP(S) URL." }
        require(excerpt.isNotBlank()) { "A supporting source excerpt is required." }
        val record = CreatorResearchEvidence(claimId, claimText.trim(), sourceTitle.trim(), sourceUrl.trim(), excerpt.trim(), publishedDate?.trim(), null, null, CreatorClaimReviewStatus.PENDING)
        write(record)
        return record
    }

    @Synchronized
    fun review(claimId: String, status: CreatorClaimReviewStatus, reviewer: String, reviewedAtEpochMillis: Long): CreatorResearchEvidence {
        validateId(claimId)
        require(status != CreatorClaimReviewStatus.PENDING) { "Review must choose a terminal decision." }
        require(reviewer.isNotBlank() && reviewedAtEpochMillis > 0L) { "Reviewer identity and review time are required." }
        val existing = load(claimId)
        val updated = existing.copy(reviewedBy = reviewer.trim(), reviewedAtEpochMillis = reviewedAtEpochMillis, status = status)
        write(updated)
        return updated
    }

    @Synchronized
    fun load(claimId: String): CreatorResearchEvidence {
        validateId(claimId)
        val file = File(root, "$claimId.properties")
        require(file.isFile) { "Research claim evidence does not exist." }
        val p = Properties().apply { FileInputStream(file).use { load(it) } }
        return CreatorResearchEvidence(
            p.required("claimId"), p.required("claimText"), p.required("sourceTitle"),
            p.required("sourceUrl"), p.required("supportingExcerpt"), p.getProperty("publishedDate").ifEmptyNull(),
            p.getProperty("reviewedBy").ifEmptyNull(), p.getProperty("reviewedAtEpochMillis")?.toLongOrNull(),
            CreatorClaimReviewStatus.valueOf(p.required("status"))
        )
    }

    /** Builds the only trusted evidence/rights snapshot accepted by timeline validation. */
    @Synchronized
    fun timelineTrustContext(assetLibrary: CreatorTrustedAssetLibrary): CreatorTimelineTrustContext =
        CreatorTimelineTrustContext(
            commerciallyClearedAssetIds = assetLibrary.commerciallyClearedAssetIds(),
            verifiedClaimIds = verifiedClaimIds()
        )
    /** Returns durable claim records in deterministic ID order for the owner review UI. */
    @Synchronized
    fun listRecords(): List<CreatorResearchEvidence> {
        if (!root.isDirectory) return emptyList()
        return root.listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(".properties") }
            .sortedBy { it.name }
            .mapNotNull { file ->
                runCatching { load(file.name.removeSuffix(".properties")) }.getOrNull()
            }
    }

    @Synchronized
    fun verifiedClaimIds(): Set<String> {
        if (!root.isDirectory) return emptySet()
        return root.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".properties") }.mapNotNull { file ->
            try {
                val claimId = file.name.removeSuffix(".properties")
                val record = load(claimId)
                if (record.status == CreatorClaimReviewStatus.VERIFIED && !record.reviewedBy.isNullOrBlank() &&
                    !record.sourceUrl.isBlank() && !record.supportingExcerpt.isBlank()
                ) claimId else null
            } catch (_: Exception) { null }
        }.toSet()
    }

    private fun write(record: CreatorResearchEvidence) {
        require(root.exists() || root.mkdirs()) { "Could not create research evidence directory." }
        val p = Properties().apply {
            setProperty("claimId", record.claimId); setProperty("claimText", record.claimText)
            setProperty("sourceTitle", record.sourceTitle); setProperty("sourceUrl", record.sourceUrl)
            setProperty("supportingExcerpt", record.supportingExcerpt); setProperty("publishedDate", record.publishedDate.orEmpty())
            setProperty("reviewedBy", record.reviewedBy.orEmpty()); setProperty("reviewedAtEpochMillis", record.reviewedAtEpochMillis?.toString().orEmpty())
            setProperty("status", record.status.name)
        }
        val temp = File(root, "${record.claimId}.part")
        FileOutputStream(temp).use { p.store(it, "DEADSHOT research evidence"); it.fd.sync() }
        val target = File(root, "${record.claimId}.properties")
        if (!temp.renameTo(target)) { temp.delete(); throw IllegalStateException("Could not commit research evidence record.") }
    }

    private fun validateId(id: String) { require(ID.matches(id)) { "Claim ID must be a safe 1-64 character identifier." } }
    private fun Properties.required(key: String): String = getProperty(key)?.takeIf { it.isNotBlank() } ?: error("Evidence field '$key' is missing.")
    private fun String?.ifEmptyNull(): String? = this?.ifBlank { null }
    private companion object { val ID = Regex("^[A-Za-z0-9_-]{1,64}$") }
}
