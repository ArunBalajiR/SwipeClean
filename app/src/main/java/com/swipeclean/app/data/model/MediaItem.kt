package com.swipeclean.app.data.model

import android.net.Uri

enum class MediaType {
    IMAGE,
    VIDEO
}

data class MediaItem(
    val id: Long,
    val contentUri: Uri,
    val displayName: String,
    val mediaType: MediaType,
    val mimeType: String,
    val sizeBytes: Long,
    val dateTakenMillis: Long,
    val durationMillis: Long,
    val width: Int,
    val height: Int,
    val monthKey: String,
    val monthLabel: String,
    val folderKey: String,
    val folderName: String,
    val folderPathHint: String
)
