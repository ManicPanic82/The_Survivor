package com.manicpanic82.survivor.domain.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PhotoStoreTest {
    private fun tempStore(now: Long = 1_700_000_000_000L): Pair<PhotoStore, File> {
        val dir = Files.createTempDirectory("survivor-photos").toFile()
        return PhotoStore(dir, nowMs = { now }) to dir
    }

    @Test fun `ensureDir creates missing directory`() {
        val root = Files.createTempDirectory("survivor-photos-root").toFile()
        val nested = File(root, "photos")
        val store = PhotoStore(nested)
        assertTrue(!nested.exists())
        store.ensureDir()
        assertTrue(nested.isDirectory)
    }

    @Test fun `filename is unique for repeated timestamps`() {
        val (store, _) = tempStore()
        val first = store.newPhotoFile()
        assertEquals("photo-1700000000000.jpg", first.name)
        first.writeBytes(byteArrayOf(1, 2, 3))
        val second = store.newPhotoFile()
        assertEquals("photo-1700000000000-1.jpg", second.name)
        second.writeBytes(byteArrayOf(4))
        val third = store.newPhotoFile()
        assertEquals("photo-1700000000000-2.jpg", third.name)
    }

    @Test fun `list count and total bytes reflect stored files`() {
        val (store, _) = tempStore()
        assertEquals(0, store.count())
        assertEquals(0L, store.totalBytes())
        val a = store.newPhotoFile(1000L).apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val b = store.newPhotoFile(2000L).apply { writeBytes(byteArrayOf(5, 6)) }
        assertEquals(listOf("photo-1000.jpg", "photo-2000.jpg"), store.listPhotos().map { it.name })
        assertEquals(2, store.count())
        assertEquals(6L, store.totalBytes())
        assertTrue(a.exists() && b.exists())
    }

    @Test fun `new photo file does not create the image itself`() {
        val (store, _) = tempStore()
        val file = store.newPhotoFile(42L)
        assertEquals("photo-42.jpg", file.name)
        assertTrue(!file.exists())
        assertEquals(0, store.count())
    }
}
