package com.swipeclean.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.model.DeckSourceType
import com.swipeclean.app.data.model.MediaGroup
import com.swipeclean.app.data.model.ReviewStatus
import com.swipeclean.app.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeTab {
    BY_MONTH,
    BY_FOLDER
}

data class HomeUiState(
    val selectedTab: HomeTab = HomeTab.BY_MONTH,
    val largestFirst: Boolean = false,
    val isScanning: Boolean = false,
    val totalItemCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val totalUnreviewedCount: Int = 0,
    val totalUnreviewedBytes: Long = 0L,
    val monthGroups: List<MediaGroup> = emptyList(),
    val folderGroups: List<MediaGroup> = emptyList(),
    val trashQueueCount: Int = 0,
    val trashQueueBytes: Long = 0L
)

class HomeViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(HomeTab.BY_MONTH)
    private val largestFirst = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.allMedia,
        repository.reviewsFlow,
        repository.isScanning,
        selectedTab,
        largestFirst
    ) { items, reviews, scanning, tab, largest ->
        val monthGroups = repository.buildMonthGroups(items, reviews)
        val folderGroups = repository.buildFolderGroups(items, reviews)

        val unreviewedItems = items.filterNot { reviews.containsKey(it.id) }
        val stagedTrashItems = items.filter { reviews[it.id] == ReviewStatus.STAGED_TRASH }

        HomeUiState(
            selectedTab = tab,
            largestFirst = largest,
            isScanning = scanning,
            totalItemCount = items.size,
            totalSizeBytes = items.sumOf { it.sizeBytes },
            totalUnreviewedCount = unreviewedItems.size,
            totalUnreviewedBytes = unreviewedItems.sumOf { it.sizeBytes },
            monthGroups = monthGroups,
            folderGroups = folderGroups,
            trashQueueCount = stagedTrashItems.size,
            trashQueueBytes = stagedTrashItems.sumOf { it.sizeBytes }
        )
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(isScanning = true)
    )

    fun selectTab(tab: HomeTab) {
        selectedTab.value = tab
    }

    fun toggleLargestFirst() {
        largestFirst.value = !largestFirst.value
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshMedia()
        }
    }

    fun resetProgress(sourceType: DeckSourceType, key: String) {
        viewModelScope.launch {
            repository.resetBucketProgress(sourceType, key)
        }
    }

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
