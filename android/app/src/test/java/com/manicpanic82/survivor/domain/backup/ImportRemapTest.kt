package com.manicpanic82.survivor.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportRemapTest {
    private fun sample() = BackupData(
        exportedAtEpochMs = 7L,
        situations = listOf(
            BackupSituation(id = "sit-1", state = "ACTIVE", title = "One", startedAt = 1L, updatedAt = 2L),
            BackupSituation(id = "sit-2", state = "CLOSED", title = "Two", startedAt = 3L, updatedAt = 4L),
        ),
        sessions = listOf(BackupSession(id = "sess-1", createdAt = 1L, updatedAt = 2L)),
        tasks = listOf(
            BackupTask(id = "task-1", situationId = "sit-1", kind = "GENERAL", state = "PROPOSED", instruction = "a", createdAt = 1L, updatedAt = 1L),
            BackupTask(id = "task-2", situationId = "sit-2", kind = "GENERAL", state = "PROPOSED", instruction = "b", createdAt = 2L, updatedAt = 2L),
        ),
        messages = listOf(
            BackupMessage(id = "msg-1", sessionId = "sess-1", role = "USER", body = "hi", createdAt = 1L, updatedAt = 1L),
        ),
        waypoints = listOf(BackupWaypoint(id = "wp-1", name = "WP", source = "MANUAL", createdAt = 1L, updatedAt = 1L)),
        contacts = listOf(BackupContact(id = "c-1", name = "Sam", createdAt = 1L, updatedAt = 1L)),
        preparedness = listOf(BackupPreparedItem(id = "p-1", listKind = "CHECKLIST", label = "Torch", createdAt = 1L, updatedAt = 1L)),
    )

    @Test fun `every id is new and FKs rewritten consistently`() {
        var n = 0
        val result = ImportRemapper.remap(sample()) { "new-${++n}" }
        val d = result.data
        val oldIds = setOf("sit-1", "sit-2", "sess-1", "task-1", "task-2", "msg-1", "wp-1", "c-1", "p-1")
        val newIds = d.situations.map { it.id } + d.sessions.map { it.id } + d.tasks.map { it.id } +
            d.messages.map { it.id } + d.waypoints.map { it.id } + d.contacts.map { it.id } + d.preparedness.map { it.id }
        assertEquals(newIds.size, newIds.toSet().size)
        assertTrue(newIds.none { it in oldIds })
        // Tasks point at the NEW situation ids of the same original rows (order preserved).
        assertEquals(d.situations[0].id, d.tasks[0].situationId)
        assertEquals(d.situations[1].id, d.tasks[1].situationId)
        assertEquals(d.sessions[0].id, d.messages[0].sessionId)
        assertEquals(0, result.report.totalDropped)
        assertEquals(9, result.report.totalImported)
    }

    @Test fun `orphan task and message are dropped and counted`() {
        val withOrphans = sample().copy(
            tasks = sample().tasks + BackupTask(
                id = "task-orphan", situationId = "missing-sit", kind = "GENERAL", state = "PROPOSED",
                instruction = "x", createdAt = 9L, updatedAt = 9L,
            ),
            messages = sample().messages + BackupMessage(
                id = "msg-orphan", sessionId = "missing-sess", role = "USER", body = "x",
                createdAt = 9L, updatedAt = 9L,
            ),
        )
        val result = ImportRemapper.remap(withOrphans) { "new-id" }
        assertEquals(1, result.report.droppedTasks)
        assertEquals(1, result.report.droppedMessages)
        assertEquals(2, result.report.totalDropped)
        assertEquals(2, result.data.tasks.size)
        assertEquals(1, result.data.messages.size)
        assertTrue(result.data.tasks.none { it.id == "task-orphan" })
    }

    @Test fun `default generator also assigns fresh uuids`() {
        val result = ImportRemapper.remap(sample())
        val ids = result.data.situations.map { it.id } + result.data.sessions.map { it.id } +
            result.data.messages.map { it.id }
        assertTrue(ids.none { it in setOf("sit-1", "sit-2", "sess-1", "msg-1") })
        assertEquals(ids.size, ids.toSet().size)
    }
}
