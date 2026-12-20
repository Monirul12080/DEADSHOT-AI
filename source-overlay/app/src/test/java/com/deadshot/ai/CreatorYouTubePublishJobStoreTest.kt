package com.deadshot.ai

import com.deadshot.ai.core.workflow.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CreatorYouTubePublishJobStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private class Protector : CreatorProjectDataProtector {
        override fun encrypt(plaintext: ByteArray) = plaintext.reversedArray()
        override fun decrypt(ciphertext: ByteArray) = ciphertext.reversedArray()
    }

    private fun job() = CreatorYouTubePublishJob(
        id = "youtube-job-001", projectId = "venus-project",
        videoPath = "/app-private/final.mp4", videoSha256 = "a".repeat(64),
        metadataSha256 = "b".repeat(64), visibility = CreatorYouTubeVisibility.PRIVATE
    )

    @Test fun encryptedJournalPersistsDraftAndListsIt() {
        val root = temporary.newFolder()
        val store = CreatorYouTubePublishJobStore(root, Protector())
        val saved = store.saveDraft(job())
        assertEquals(CreatorYouTubeJobState.DRAFT, saved.state)
        assertEquals(saved, store.get(saved.id))
        assertEquals(saved.id, store.list().single().id)
        val disk = root.resolve("youtube-publish-jobs/youtube-job-001.json").readText()
        assertFalse("Journal must not expose the job ID as plaintext.", disk.contains("youtube-job-001"))
    }

    @Test fun uploadCannotBeginWithoutExactOwnerApproval() {
        val store = CreatorYouTubePublishJobStore(temporary.newFolder(), Protector())
        store.saveDraft(job())
        try {
            store.beginUpload("youtube-job-001")
            fail("Upload must require approval.")
        } catch (_: IllegalStateException) { }
        val approval = CreatorYouTubePublishApproval(
            "a".repeat(64), "b".repeat(64), CreatorYouTubeVisibility.PRIVATE,
            System.currentTimeMillis(), true
        )
        store.approve("youtube-job-001", approval)
        assertEquals(CreatorYouTubeJobState.UPLOAD_PENDING, store.beginUpload("youtube-job-001").state)
        assertEquals(1, store.get("youtube-job-001")!!.attempts)
    }

    @Test fun failedUploadCanRetryOnlyWithTheStoredApproval() {
        val store = CreatorYouTubePublishJobStore(temporary.newFolder(), Protector())
        store.saveDraft(job())
        store.approve("youtube-job-001", CreatorYouTubePublishApproval(
            "a".repeat(64), "b".repeat(64), CreatorYouTubeVisibility.PRIVATE,
            System.currentTimeMillis(), true
        ))
        store.beginUpload("youtube-job-001")
        store.markFailed("youtube-job-001", "Network interrupted")
        assertEquals(CreatorYouTubeJobState.UPLOAD_PENDING, store.beginUpload("youtube-job-001").state)
        assertEquals(2, store.get("youtube-job-001")!!.attempts)
    }

    @Test fun savingChangedVideoCreatesAnUnapprovedDraft() {
        val store = CreatorYouTubePublishJobStore(temporary.newFolder(), Protector())
        store.saveDraft(job())
        store.approve("youtube-job-001", CreatorYouTubePublishApproval(
            "a".repeat(64), "b".repeat(64), CreatorYouTubeVisibility.PRIVATE,
            System.currentTimeMillis(), true
        ))
        val changed = store.get("youtube-job-001")!!.copy(videoSha256 = "c".repeat(64))
        val draft = store.saveDraft(changed)
        assertEquals(CreatorYouTubeJobState.DRAFT, draft.state)
        assertNull(draft.approval)
        try {
            store.beginUpload("youtube-job-001")
            fail("Changed video must not reuse the previous approval.")
        } catch (_: IllegalStateException) { }
    }
}
