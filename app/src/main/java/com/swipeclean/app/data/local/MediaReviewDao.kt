package com.swipeclean.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.swipeclean.app.data.model.ReviewStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaReviewDao {

    @Query("SELECT * FROM media_reviews")
    fun observeAll(): Flow<List<MediaReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: MediaReviewEntity)

    @Query("DELETE FROM media_reviews WHERE media_id = :mediaId")
    suspend fun deleteById(mediaId: Long)

    @Query("DELETE FROM media_reviews WHERE media_id IN (:mediaIds)")
    suspend fun deleteByIdsRaw(mediaIds: List<Long>)

    @Query("DELETE FROM media_reviews WHERE media_id IN (:mediaIds) AND status = :status")
    suspend fun deleteByIdsAndStatusRaw(mediaIds: List<Long>, status: ReviewStatus)

    @Transaction
    suspend fun deleteByIds(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        mediaIds.chunked(900).forEach { chunk ->
            deleteByIdsRaw(chunk)
        }
    }

    @Transaction
    suspend fun resetKeptForIds(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        mediaIds.chunked(900).forEach { chunk ->
            deleteByIdsAndStatusRaw(chunk, ReviewStatus.KEPT)
        }
    }
}
