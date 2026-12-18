package com.deadshot.ai

import com.deadshot.ai.core.workflow.CreatorProjectHistoryStore
import com.deadshot.ai.core.workflow.CreatorProjectRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CreatorProjectHistoryStoreTest {
    private fun withStore(block: (CreatorProjectHistoryStore) -> Unit) {
        val root = Files.createTempDirectory("deadshot-project-history").toFile()
        try {
            block(CreatorProjectHistoryStore(root))
        } finally {
            root.deleteRecursively()
        }
    }

    private fun project(
        id: String = "creator-project01",
        content: String = "First script draft",
        status: String = "RUNNING"
    ) = CreatorProjectRecord(
        id = id,
        title = "YouTube Documentary · Venus",
        format = "YouTube Documentary",
        topic = "Venus",
        status = status,
        content = content
    )

    @Test
    fun saveUpdateAndVersionHistoryArePersistent() = withStore { store ->
        store.save(project())
        store.save(project(content = "Revised script", status = "COMPLETED"))

        val current = store.get("creator-project01")
        assertNotNull(current)
        assertEquals("Revised script", current?.content)
        assertEquals("COMPLETED", current?.status)
        assertEquals(1, store.versionHistory("creator-project01").size)
        assertEquals("First script draft", store.versionHistory("creator-project01").first().snapshot.content)
    }

    @Test
    fun archiveRestoreAndSoftDeleteAreRecoverable() = withStore { store ->
        store.save(project())
        assertTrue(store.archive("creator-project01"))
        assertTrue(store.list().isEmpty())
        assertEquals(1, store.list(includeArchived = true).size)

        assertTrue(store.restore("creator-project01"))
        assertEquals(1, store.list().size)

        assertTrue(store.delete("creator-project01"))
        assertTrue(store.list().isEmpty())
        assertEquals(1, store.list(includeDeleted = true).size)
        assertTrue(store.restore("creator-project01"))
        assertEquals(1, store.list().size)
    }

    @Test
    fun restoreVersionCreatesNewSnapshotAndRestoresPriorContent() = withStore { store ->
        store.save(project())
        store.save(project(content = "Second draft"))
        val firstVersion = store.versionHistory("creator-project01").single()

        assertTrue(store.restoreVersion("creator-project01", firstVersion.id))
        assertEquals("First script draft", store.get("creator-project01")?.content)
        assertEquals(2, store.versionHistory("creator-project01").size)
    }

    @Test
    fun permanentDeleteRemovesProjectAndVersions() = withStore { store ->
        store.save(project())
        store.save(project(content = "Second draft"))
        assertTrue(store.permanentlyDelete("creator-project01"))
        assertNull(store.get("creator-project01"))
        assertTrue(store.versionHistory("creator-project01").isEmpty())
        assertFalse(store.permanentlyDelete("creator-project01"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun traversalLikeProjectIdsAreRejected() = withStore { store ->
        store.get("../unsafe")
    }
}
