package com.swipeclean.app.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.swipeclean.app.data.local.MediaReviewDao
import com.swipeclean.app.data.local.MediaReviewEntity
import com.swipeclean.app.data.model.DeckSelection
import com.swipeclean.app.data.model.DeckSourceType
import com.swipeclean.app.data.model.MediaGroup
import com.swipeclean.app.data.model.MediaItem
import com.swipeclean.app.data.model.MediaType
import com.swipeclean.app.data.model.ReviewStatus
import com.swipeclean.app.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File

data class FolderMeta(
    val folderKey: String,
    val folderName: String,
    val pathHint: String
)

object FolderClassifier {

    /**
     * Derives a stable folder key and user-friendly folder name across all Android storage layouts,
     * including Android/media/com.whatsapp/... and Android 10+ RELATIVE_PATH / legacy DATA paths.
     */
    fun classify(
        relativePath: String?,
        legacyDataPath: String?,
        bucketId: String?,
        bucketDisplayName: String?
    ): FolderMeta {
        val normalizedRel = normalizeRelativePath(relativePath, legacyDataPath)
        val trimmedRel = normalizedRel.trim('/')

        val friendlyName = when {
            trimmedRel.equals("DCIM/Camera", ignoreCase = true) -> "Camera"
            trimmedRel.contains("WhatsApp Images", ignoreCase = true) -> "WhatsApp Images"
            trimmedRel.contains("WhatsApp Video", ignoreCase = true) -> "WhatsApp Video"
            trimmedRel.contains("WhatsApp Animated Gifs", ignoreCase = true) -> "WhatsApp GIFs"
            trimmedRel.contains("WhatsApp Business Images", ignoreCase = true) -> "WA Business Images"
            trimmedRel.contains("WhatsApp Business Video", ignoreCase = true) -> "WA Business Video"
            trimmedRel.contains("Telegram Images", ignoreCase = true) -> "Telegram Images"
            trimmedRel.contains("Telegram Video", ignoreCase = true) -> "Telegram Video"
            trimmedRel.endsWith("/Telegram", ignoreCase = true) ||
                trimmedRel.equals("Telegram", ignoreCase = true) -> "Telegram"
            trimmedRel.contains("Screenshots", ignoreCase = true) -> "Screenshots"
            trimmedRel.contains("Screenrecordings", ignoreCase = true) ||
                trimmedRel.contains("Screen recordings", ignoreCase = true) ||
                trimmedRel.contains("Screen_Recordings", ignoreCase = true) -> "Screen Recordings"
            trimmedRel.equals("Download", ignoreCase = true) ||
                trimmedRel.equals("Downloads", ignoreCase = true) -> "Downloads"
            trimmedRel.contains("Instagram", ignoreCase = true) -> "Instagram"
            !bucketDisplayName.isNullOrBlank() -> bucketDisplayName
            trimmedRel.isNotEmpty() -> trimmedRel.substringAfterLast('/')
            else -> "Internal Storage"
        }

        val stableKey = when {
            trimmedRel.isNotEmpty() -> "path:${trimmedRel.lowercase()}"
            !bucketId.isNullOrBlank() -> "bucket:$bucketId"
            else -> "name:${friendlyName.lowercase()}"
        }

        val pathHint = trimmedRel.ifEmpty { friendlyName }
        return FolderMeta(
            folderKey = stableKey,
            folderName = friendlyName,
            pathHint = pathHint
        )
    }

    private fun normalizeRelativePath(relativePath: String?, legacyDataPath: String?): String {
        if (!relativePath.isNullOrBlank()) {
            return relativePath.replace('\\', '/').trimEnd('/')
        }
        if (!legacyDataPath.isNullOrBlank()) {
            val parent = File(legacyDataPath).parent ?: return ""
            // Strip common primary/external root prefixes such as /storage/emulated/0/
            val markers = listOf("/storage/emulated/0/", "/sdcard/", "/storage/self/primary/")
            for (marker in markers) {
                val idx = parent.indexOf(marker, ignoreCase = true)
                if (idx >= 0) {
                    return parent.substring(idx + marker.length).trim('/')
                }
            }
            // SD card or secondary volume: /storage/XXXX-XXXX/Folder
            val storageRegex = Regex("^/storage/[^/]+/(.+)$")
            val match = storageRegex.find(parent)
            if (match != null) {
                return match.groupValues[1].trim('/')
            }
            return parent.trim('/')
        }
        return ""
    }
}

class MediaRepository(
    context: Context,
    private val reviewDao: MediaReviewDao
) {
    private val appContext = context.applicationContext
    private val contentResolver: ContentResolver = appContext.contentResolver

    private val _allMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    val allMedia: StateFlow<List<MediaItem>> = _allMedia.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val reviewsFlow: Flow<Map<Long, ReviewStatus>> =
        combine(reviewDao.observeAll()) { array ->
            array[0].associate { it.mediaId to it.status }
        }

    private var observerRegistered = false

    fun registerMediaObserver(onExternalChange: () -> Unit) {
        if (observerRegistered) return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                onExternalChange()
            }
        }
        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )
        contentResolver.registerContentObserver(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )
        observerRegistered = true
    }

    suspend fun refreshMedia() {
        _isScanning.value = true
        try {
            val scanned = withContext(Dispatchers.IO) {
                val images = queryMediaCollection(
                    uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    mediaType = MediaType.IMAGE
                )
                val videos = queryMediaCollection(
                    uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    mediaType = MediaType.VIDEO
                )
                (images + videos).sortedByDescending { it.dateTakenMillis }
            }
            _allMedia.value = scanned
        } finally {
            _isScanning.value = false
        }
    }

    @Suppress("DEPRECATION")
    private fun queryMediaCollection(uri: Uri, mediaType: MediaType): List<MediaItem> {
        val items = ArrayList<MediaItem>(512)

        val projectionList = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.DATA
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.MediaColumns.RELATIVE_PATH)
        }
        if (mediaType == MediaType.VIDEO) {
            projectionList.add(MediaStore.Video.VideoColumns.DURATION)
        }

        // Exclude trashed or pending files on Android 10/11+
        val selectionParts = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            selectionParts.add("${MediaStore.MediaColumns.IS_TRASHED} = 0")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selectionParts.add("${MediaStore.MediaColumns.IS_PENDING} = 0")
        }
        val selection = if (selectionParts.isEmpty()) null else selectionParts.joinToString(" AND ")

        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        contentResolver.query(
            uri,
            projectionList.toTypedArray(),
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val dateTakenCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
            val dateModifiedCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val widthCol = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
            val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            } else -1
            val durationCol = if (mediaType == MediaType.VIDEO) {
                cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
            } else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""

                val rawDateTaken = if (dateTakenCol >= 0) cursor.getLong(dateTakenCol) else 0L
                val rawDateModified = if (dateModifiedCol >= 0) cursor.getLong(dateModifiedCol) else 0L
                val rawDateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
                val timestampMillis = resolveTimestampMillis(rawDateTaken, rawDateModified, rawDateAdded)

                val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol) else null
                val bucketName = if (bucketNameCol >= 0) cursor.getString(bucketNameCol) else null
                val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                val legacyPath = if (dataCol >= 0) cursor.getString(dataCol) else null

                val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                val duration = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L

                val (monthKey, monthLabel) = FormatUtils.toMonthKeyAndLabel(timestampMillis)
                val folderMeta = FolderClassifier.classify(
                    relativePath = relPath,
                    legacyDataPath = legacyPath,
                    bucketId = bucketId,
                    bucketDisplayName = bucketName
                )

                val contentUri = ContentUris.withAppendedId(uri, id)
                items.add(
                    MediaItem(
                        id = id,
                        contentUri = contentUri,
                        displayName = displayName.ifEmpty { "Media_$id" },
                        mediaType = mediaType,
                        mimeType = mimeType,
                        sizeBytes = size,
                        dateTakenMillis = timestampMillis,
                        durationMillis = duration,
                        width = width,
                        height = height,
                        monthKey = monthKey,
                        monthLabel = monthLabel,
                        folderKey = folderMeta.folderKey,
                        folderName = folderMeta.folderName,
                        folderPathHint = folderMeta.pathHint
                    )
                )
            }
        }

        return items
    }

    private fun resolveTimestampMillis(
        dateTaken: Long,
        dateModifiedSec: Long,
        dateAddedSec: Long
    ): Long {
        if (dateTaken > 0L) {
            return if (dateTaken < 100_000_000_000L) dateTaken * 1000L else dateTaken
        }
        if (dateModifiedSec > 0L) return dateModifiedSec * 1000L
        if (dateAddedSec > 0L) return dateAddedSec * 1000L
        return 0L
    }

    fun buildMonthGroups(
        items: List<MediaItem>,
        reviews: Map<Long, ReviewStatus>
    ): List<MediaGroup> {
        return items
            .groupBy { it.monthKey }
            .entries
            .sortedByDescending { it.key }
            .map { (monthKey, groupItems) ->
                val reviewed = groupItems.count { reviews.containsKey(it.id) }
                val totalBytes = groupItems.sumOf { it.sizeBytes }
                val unreviewedBytes = groupItems
                    .filterNot { reviews.containsKey(it.id) }
                    .sumOf { it.sizeBytes }
                val label = groupItems.firstOrNull()?.monthLabel ?: monthKey
                val preview = groupItems.firstOrNull { !reviews.containsKey(it.id) }?.contentUri
                    ?: groupItems.firstOrNull()?.contentUri
                MediaGroup(
                    id = monthKey,
                    title = label,
                    subtitle = "${groupItems.size} items • ${FormatUtils.formatBytes(totalBytes)}",
                    totalCount = groupItems.size,
                    reviewedCount = reviewed,
                    totalSizeBytes = totalBytes,
                    unreviewedSizeBytes = unreviewedBytes,
                    previewUri = preview,
                    isMonth = true
                )
            }
    }

    fun buildFolderGroups(
        items: List<MediaItem>,
        reviews: Map<Long, ReviewStatus>
    ): List<MediaGroup> {
        return items
            .groupBy { it.folderKey }
            .entries
            .map { (folderKey, groupItems) ->
                val reviewed = groupItems.count { reviews.containsKey(it.id) }
                val totalBytes = groupItems.sumOf { it.sizeBytes }
                val unreviewedBytes = groupItems
                    .filterNot { reviews.containsKey(it.id) }
                    .sumOf { it.sizeBytes }
                val first = groupItems.first()
                val preview = groupItems.firstOrNull { !reviews.containsKey(it.id) }?.contentUri
                    ?: first.contentUri
                MediaGroup(
                    id = folderKey,
                    title = first.folderName,
                    subtitle = "${first.folderPathHint} • ${groupItems.size} items",
                    totalCount = groupItems.size,
                    reviewedCount = reviewed,
                    totalSizeBytes = totalBytes,
                    unreviewedSizeBytes = unreviewedBytes,
                    previewUri = preview,
                    isMonth = false
                )
            }
            .sortedByDescending { it.totalSizeBytes }
    }

    fun getDeckItems(
        selection: DeckSelection,
        allItems: List<MediaItem>,
        reviews: Map<Long, ReviewStatus>
    ): List<MediaItem> {
        val filteredByBucket = when (selection.sourceType) {
            DeckSourceType.MONTH -> allItems.filter { it.monthKey == selection.key }
            DeckSourceType.FOLDER -> allItems.filter { it.folderKey == selection.key }
            DeckSourceType.ALL_LARGEST -> allItems
        }
        val unreviewed = filteredByBucket.filterNot { reviews.containsKey(it.id) }
        return if (selection.largestFirst || selection.sourceType == DeckSourceType.ALL_LARGEST) {
            unreviewed.sortedByDescending { it.sizeBytes }
        } else {
            unreviewed.sortedByDescending { it.dateTakenMillis }
        }
    }

    fun getBucketTotalCount(
        selection: DeckSelection,
        allItems: List<MediaItem>
    ): Int {
        return when (selection.sourceType) {
            DeckSourceType.MONTH -> allItems.count { it.monthKey == selection.key }
            DeckSourceType.FOLDER -> allItems.count { it.folderKey == selection.key }
            DeckSourceType.ALL_LARGEST -> allItems.size
        }
    }

    suspend fun markReviewed(mediaId: Long, status: ReviewStatus) {
        reviewDao.upsert(
            MediaReviewEntity(
                mediaId = mediaId,
                status = status,
                reviewedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun undoReview(mediaId: Long, previousStatus: ReviewStatus?) {
        if (previousStatus == null) {
            reviewDao.deleteById(mediaId)
        } else {
            markReviewed(mediaId, previousStatus)
        }
    }

    suspend fun unstageFromTrash(mediaIds: List<Long>) {
        reviewDao.deleteByIds(mediaIds)
    }

    suspend fun removeDeletedReviews(mediaIds: List<Long>) {
        reviewDao.deleteByIds(mediaIds)
    }

    suspend fun resetBucketProgress(sourceType: DeckSourceType, key: String) {
        val idsInBucket = when (sourceType) {
            DeckSourceType.MONTH -> _allMedia.value.filter { it.monthKey == key }.map { it.id }
            DeckSourceType.FOLDER -> _allMedia.value.filter { it.folderKey == key }.map { it.id }
            DeckSourceType.ALL_LARGEST -> _allMedia.value.map { it.id }
        }
        reviewDao.resetKeptForIds(idsInBucket)
    }
}
