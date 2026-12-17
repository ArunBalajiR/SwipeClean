package com.swipeclean.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.swipeclean.app.data.model.ReviewStatus

class ReviewStatusConverters {
    @TypeConverter
    fun fromStatus(status: ReviewStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): ReviewStatus = ReviewStatus.valueOf(value)
}

@Database(
    entities = [MediaReviewEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(ReviewStatusConverters::class)
abstract class SwipeCleanDatabase : RoomDatabase() {
    abstract fun mediaReviewDao(): MediaReviewDao

    companion object {
        @Volatile
        private var instance: SwipeCleanDatabase? = null

        fun getInstance(context: Context): SwipeCleanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwipeCleanDatabase::class.java,
                    "swipeclean.db"
                ).build().also { instance = it }
            }
        }
    }
}
