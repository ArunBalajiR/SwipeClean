package com.swipeclean.app.data.model

data class MediaGroup(
    val id: String,
    val title: String,
    val subtitle: String,
    val totalCount: Int,
    val reviewedCount: Int,
    val totalSizeBytes: Long,
    val unreviewedSizeBytes: Long,
    val previewUri: android.net.Uri?,
    val isMonth: Boolean
) {
    val unreviewedCount: Int get() = (totalCount - reviewedCount).coerceAtLeast(0)
    val progressFraction: Float
        get() = if (totalCount == 0) 1f else (reviewedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

enum class DeckSourceType {
    MONTH,
    FOLDER,
    ALL_LARGEST
}

data class DeckSelection(
    val sourceType: DeckSourceType,
    val key: String,
    val title: String,
    val largestFirst: Boolean
)
