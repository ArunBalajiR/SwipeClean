package com.swipeclean.app

import com.swipeclean.app.data.repository.FolderClassifier
import com.swipeclean.app.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MediaGroupingTest {

    @Test
    fun `classifies WhatsApp, Camera, Screenshots, Downloads, Telegram, Instagram folders`() {
        val camera = FolderClassifier.classify(
            relativePath = "DCIM/Camera/",
            legacyDataPath = null,
            bucketId = "1",
            bucketDisplayName = "Camera"
        )
        assertEquals("Camera", camera.folderName)

        val waImages = FolderClassifier.classify(
            relativePath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/",
            legacyDataPath = null,
            bucketId = "2",
            bucketDisplayName = "WhatsApp Images"
        )
        assertEquals("WhatsApp Images", waImages.folderName)

        val waVideo = FolderClassifier.classify(
            relativePath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/",
            legacyDataPath = null,
            bucketId = "3",
            bucketDisplayName = "WhatsApp Video"
        )
        assertEquals("WhatsApp Video", waVideo.folderName)
        assertNotEquals(waImages.folderKey, waVideo.folderKey)

        val screenshots = FolderClassifier.classify(
            relativePath = "Pictures/Screenshots/",
            legacyDataPath = null,
            bucketId = "4",
            bucketDisplayName = "Screenshots"
        )
        assertEquals("Screenshots", screenshots.folderName)

        val screenRec = FolderClassifier.classify(
            relativePath = "Movies/Screenrecordings/",
            legacyDataPath = null,
            bucketId = "5",
            bucketDisplayName = "Screenrecordings"
        )
        assertEquals("Screen Recordings", screenRec.folderName)

        val downloads = FolderClassifier.classify(
            relativePath = "Download/",
            legacyDataPath = null,
            bucketId = "6",
            bucketDisplayName = "Download"
        )
        assertEquals("Downloads", downloads.folderName)

        val telegram = FolderClassifier.classify(
            relativePath = "Pictures/Telegram/",
            legacyDataPath = null,
            bucketId = "7",
            bucketDisplayName = "Telegram"
        )
        assertEquals("Telegram", telegram.folderName)

        val instagram = FolderClassifier.classify(
            relativePath = "Pictures/Instagram/",
            legacyDataPath = null,
            bucketId = "8",
            bucketDisplayName = "Instagram"
        )
        assertEquals("Instagram", instagram.folderName)
    }

    @Test
    fun `legacy path fallback derives WhatsApp folder cleanly`() {
        val meta = FolderClassifier.classify(
            relativePath = null,
            legacyDataPath = "/storage/emulated/0/WhatsApp/Media/WhatsApp Video/VID-20261217-WA0001.mp4",
            bucketId = "9",
            bucketDisplayName = "WhatsApp Video"
        )
        assertEquals("WhatsApp Video", meta.folderName)
        assertEquals("path:whatsapp/media/whatsapp video", meta.folderKey)
    }

    @Test
    fun `formatBytes and formatDuration render expected compact labels`() {
        assertEquals("0 MB", FormatUtils.formatBytes(0L))
        assertEquals("14.6 MB", FormatUtils.formatBytes((14.6 * 1024 * 1024).toLong()))
        assertEquals("840 MB", FormatUtils.formatBytes(840L * 1024 * 1024))
        assertEquals("1.8 GB", FormatUtils.formatBytes((1.8 * 1024 * 1024 * 1024).toLong()))

        assertEquals("0:18", FormatUtils.formatDuration(18_000L))
        assertEquals("1:05", FormatUtils.formatDuration(65_000L))
        assertEquals("1:02:03", FormatUtils.formatDuration(3_723_000L))
    }
}
