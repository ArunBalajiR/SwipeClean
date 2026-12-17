package com.swipeclean.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.memory.MemoryCache
import com.swipeclean.app.data.local.SwipeCleanDatabase
import com.swipeclean.app.data.repository.MediaRepository

class SwipeCleanApp : Application(), ImageLoaderFactory {

    val database: SwipeCleanDatabase by lazy {
        SwipeCleanDatabase.getInstance(this)
    }

    val mediaRepository: MediaRepository by lazy {
        MediaRepository(this, database.mediaReviewDao())
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .crossfade(false) // Crisp, instant 60fps card transitions without fade lag
            .build()
    }
}
