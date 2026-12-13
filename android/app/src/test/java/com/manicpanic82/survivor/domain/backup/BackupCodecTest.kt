package com.manicpanic82.survivor.domain.backup

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private fun sample() = BackupData(
        exportedAtEpochMs = 1_700_000_000_000L,
        situations = listOf(
            BackupSituation(
                id = "sit-1", state = "ACTIVE", title = "Lost \"near\" café ☃",
                userSummary = "line one\nline two \\ backslash \\path", startedAt = 100L, updatedAt = 200L,
            )
        ),
        sessions = listOf(BackupSession(id = "sess-1", createdAt = 100L, updatedAt = 200L)),
        tasks = listOf(
            BackupTask(
                id = "task-1", situationId = "sit-1", kind = "GENERAL", state = "PROPOSED",
                instruction = "Say \"hi\"\nthen go", createdAt = 110L, updatedAt = 120L,
            )
        ),
        messages = listOf(
            BackupMessage(
                id = "msg-1", sessionId = "sess-1", role = "USER",
                body = "quote \" backslash \\ newline\n unicode café ☃ emoji 🚑",
                createdAt = 130L, updatedAt = 130L,
            )
        ),
        waypoints = listOf(
            BackupWaypoint(
                id = "wp-1", name = "Car park", latitude = 51.5, longitude = -0.12, accuracyM = 12f,
                source = "GPS", note = null, createdAt = 140L, updatedAt = 150L,
            )
        ),
        contacts = listOf(
            BackupContact(id = "c-1", name = "Sam \"The\" Contact", phoneLabel = "999", createdAt = 160L, updatedAt = 170L)
        ),
        preparedness = listOf(
            BackupPreparedItem(
                id = "p-1", listKind = "INVENTORY", label = "Water \\ 2L", quantity = "2",
                expiryDate = "20000", done = true, createdAt = 180L, updatedAt = 190L,
            )
        ),
    )

    @Test fun `roundtrip preserves quotes newlines unicode and backslashes`() {
        val original = sample()
        val decoded = BackupCodec.decode(BackupCodec.encode(original))
        assertTrue(decoded is AppResult.Success)
        assertEquals(original, (decoded as AppResult.Success).data)
    }

    @Test fun `empty lists roundtrip`() {
        val original = BackupData(exportedAtEpochMs = 42L)
        val decoded = BackupCodec.decode(BackupCodec.encode(original))
        assertEquals(original, (decoded as AppResult.Success).data)
    }

    @Test fun `unsupported format version is rejected typed`() {
        val future = BackupCodec.encode(sample().copy(formatVersion = 2))
        val decoded = BackupCodec.decode(future)
        assertTrue(decoded is AppResult.Failure)
        assertEquals(DomainError.ValidationDenied, (decoded as AppResult.Failure).error)
    }

    @Test fun `malformed json is rejected typed not thrown`() {
        for (bad in listOf("", "{not json", "[]", "{\"formatVersion\":}", "null")) {
            val decoded = BackupCodec.decode(bad)
            assertTrue("expected failure for: $bad", decoded is AppResult.Failure)
            assertEquals(DomainError.ValidationDenied, (decoded as AppResult.Failure).error)
        }
    }
}
