package com.manicpanic82.survivor.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupFileStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun `write creates dir file and roundtrips content`() {
        val dir = tmp.newFolder("exports")
        val store = BackupFileStore(dir)
        val file = store.writeNew("{\"k\":1}", atEpochMs = 1_700_000_000_000L)
        assertTrue(file.exists())
        assertEquals("{\"k\":1}", file.readText(Charsets.UTF_8))
        assertTrue(file.name.startsWith("survivor-backup-"))
        assertTrue(file.name.endsWith(".json"))
    }

    @Test fun `second write in same second gets a unique suffixed name`() {
        val store = BackupFileStore(tmp.newFolder("exports2"))
        val first = store.writeNew("one", atEpochMs = 1_700_000_000_000L)
        val second = store.writeNew("two", atEpochMs = 1_700_000_000_000L)
        assertEquals(first.name, "survivor-backup-20231114-221320.json")
        assertTrue(second.name != first.name)
        assertTrue(second.name.contains("-1.json"))
        assertEquals(2, store.count())
    }

    @Test fun `list is sorted and ignores non-backup files`() {
        val store = BackupFileStore(tmp.newFolder("exports3"))
        store.writeNew("b", atEpochMs = 1_700_000_060_000L)
        store.writeNew("a", atEpochMs = 1_700_000_000_000L)
        java.io.File(store.dir, "notes.txt").writeText("ignore me")
        val listed = store.listBackups()
        assertEquals(2, listed.size)
        assertEquals(listed.map { it.name }.sorted(), listed.map { it.name })
        assertEquals("a", listed[0].readText())
    }
}
