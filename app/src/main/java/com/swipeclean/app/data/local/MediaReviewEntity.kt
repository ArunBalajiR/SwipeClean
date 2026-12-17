package com.swipeclean.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.swipeclean.app.data.model.ReviewStatus

@Entity(tableName = "media_reviews")
data class MediaReviewEntity(
    @PrimaryKey
    @ColumnInfo(name = "media_id")
    val mediaId: Long,
    @ColumnInfo(name = "status")
    val status: ReviewStatus,
    @ColumnInfo(name = "reviewed_at")
    val reviewedAt: Long
)
