package com.sabbirtop111.sabbircloud.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupFolderFilterTest {

    @Test
    fun `all mode allows everything by default`() {
        val filter = BackupFolderFilter()
        assertTrue(filter.isDefault)
        assertTrue(filter.allows(FileCategory.IMAGE, 10))
        assertTrue(filter.allows(FileCategory.VIDEO, Long.MAX_VALUE))
        assertTrue(filter.allows(FileCategory.OTHER, 10))
    }

    @Test
    fun `photos mode rejects videos and other files`() {
        val filter = BackupFolderFilter(BackupFolderFilter.Mode.PHOTOS)
        assertTrue(filter.allows(FileCategory.IMAGE, 10))
        assertFalse(filter.allows(FileCategory.VIDEO, 10))
        assertFalse(filter.allows(FileCategory.OTHER, 10))
    }

    @Test
    fun `videos mode rejects photos`() {
        val filter = BackupFolderFilter(BackupFolderFilter.Mode.VIDEOS)
        assertTrue(filter.allows(FileCategory.VIDEO, 10))
        assertFalse(filter.allows(FileCategory.IMAGE, 10))
    }

    @Test
    fun `size limit applies on top of mode`() {
        val filter = BackupFolderFilter(BackupFolderFilter.Mode.ALL, maxSizeMb = 1)
        assertTrue(filter.allows(FileCategory.IMAGE, 1024 * 1024))
        assertFalse(filter.allows(FileCategory.IMAGE, 1024 * 1024 + 1))
    }

    @Test
    fun `encode and decode round trip`() {
        val filter = BackupFolderFilter(BackupFolderFilter.Mode.VIDEOS, maxSizeMb = 500)
        val entry = BackupFolderFilter.encode("/sdcard/Videos|odd", filter)
        val decoded = BackupFolderFilter.decode(entry)
        assertEquals("/sdcard/Videos|odd", decoded?.first)
        assertEquals(filter, decoded?.second)
    }

    @Test
    fun `malformed entries are ignored`() {
        assertEquals(null, BackupFolderFilter.decode("no-separator"))
        assertEquals(null, BackupFolderFilter.decode("|PHOTOS|10"))
        assertEquals(null, BackupFolderFilter.decode("/x|WRONG|10"))
        assertEquals(1, BackupFolderFilter.parse(setOf("nope", "/x|PHOTOS|0")).size)
    }
}
