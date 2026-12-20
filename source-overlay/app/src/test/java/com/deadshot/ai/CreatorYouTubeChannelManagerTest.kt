package com.deadshot.ai

import com.deadshot.ai.core.workflow.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorYouTubeChannelManagerTest {
    private val now = 1_800_000_000_000L

    private fun approval(
        action: CreatorYouTubeActionKind = CreatorYouTubeActionKind.REPLY_COMMENT,
        resourceId: String = "comment-1",
        digest: String = "abc123",
        expiresAt: Long = now + 60_000L
    ) = CreatorYouTubeChannelActionApproval(
        action = action,
        resourceId = resourceId,
        payloadSha256 = digest,
        approvedAtEpochMillis = now - 1_000L,
        expiresAtEpochMillis = expiresAt,
        ownerConfirmed = true
    )

    @Test fun exactFreshApprovalPasses() {
        val action = CreatorYouTubeChannelAction(
            CreatorYouTubeActionKind.REPLY_COMMENT, "comment-1", "abc123", approval()
        )
        assertTrue(CreatorYouTubeChannelActionGate.validate(action, now).isEmpty())
    }

    @Test fun missingApprovalIsRejected() {
        val action = CreatorYouTubeChannelAction(
            CreatorYouTubeActionKind.REPLY_COMMENT, "comment-1", "abc123", null
        )
        assertTrue(CreatorYouTubeChannelActionGate.validate(action, now).isNotEmpty())
    }

    @Test fun approvalCannotBeReusedForChangedReplyOrDifferentComment() {
        val original = approval()
        val changedPayload = CreatorYouTubeChannelAction(
            CreatorYouTubeActionKind.REPLY_COMMENT, "comment-1", "changed", original
        )
        val changedResource = CreatorYouTubeChannelAction(
            CreatorYouTubeActionKind.REPLY_COMMENT, "comment-2", "abc123", original
        )
        assertTrue(CreatorYouTubeChannelActionGate.validate(changedPayload, now).isNotEmpty())
        assertTrue(CreatorYouTubeChannelActionGate.validate(changedResource, now).isNotEmpty())
    }

    @Test fun expiredOrUnconfirmedApprovalIsRejected() {
        val expired = approval(expiresAt = now - 1L)
        val unconfirmed = approval().copy(ownerConfirmed = false)
        assertTrue(CreatorYouTubeChannelActionGate.validate(
            CreatorYouTubeChannelAction(CreatorYouTubeActionKind.REPLY_COMMENT, "comment-1", "abc123", expired), now
        ).isNotEmpty())
        assertTrue(CreatorYouTubeChannelActionGate.validate(
            CreatorYouTubeChannelAction(CreatorYouTubeActionKind.REPLY_COMMENT, "comment-1", "abc123", unconfirmed), now
        ).isNotEmpty())
    }

    @Test fun resumableUploadSessionAcceptsOnlyTheExpectedGoogleEndpoint() {
        val valid = validateYouTubeUploadSessionUrl(
            "https://www.googleapis.com/upload/youtube/v3/videos?upload_id=opaque-session"
        )
        assertEquals("www.googleapis.com", valid.host)
        assertTrue(runCatching {
            validateYouTubeUploadSessionUrl("http://www.googleapis.com/upload/youtube/v3/videos?upload_id=x")
        }.isFailure)
        assertTrue(runCatching {
            validateYouTubeUploadSessionUrl("https://attacker.example/upload/youtube/v3/videos?upload_id=x")
        }.isFailure)
        assertTrue(runCatching {
            validateYouTubeUploadSessionUrl("https://user:token@www.googleapis.com/upload/youtube/v3/videos?upload_id=x")
        }.isFailure)
        assertTrue(runCatching {
            validateYouTubeUploadSessionUrl("https://www.googleapis.com/other?upload_id=x")
        }.isFailure)
        assertTrue(runCatching {
            validateYouTubeUploadSessionUrl("https://www.googleapis.com/upload/youtube/v3/videos")
        }.isFailure)
    }

    @Test fun everyMutationRequiresOwnerApprovalByDefault() {
        CreatorYouTubeActionKind.entries.forEach {
            assertEquals(CreatorYouTubeApprovalMode.OWNER_APPROVAL, CreatorYouTubeAutomationPolicy.approvalMode(it))
        }
    }
}
