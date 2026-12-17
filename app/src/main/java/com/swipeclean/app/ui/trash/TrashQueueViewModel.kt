package com.swipeclean.app.ui.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.model.MediaItem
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

data class TrashQueueUiState(
    val stagedItems: List<MediaItem> = emptyList(),
    val deselectedIds: Set<Long> = emptySet(),
    val isDeleting: Boolean = false,
    val statusMessage: String? = null
) {
    val selectedItems: List<MediaItem>
        get() = stagedItems.filterNot { deselectedIds.contains(it.id) }

    val selectedCount: Int get() = selectedItems.size
    val selectedBytes: Long get() = selectedItems.sumOf { it.sizeBytes }
    val uncheckedCount: Int get() = stagedItems.count { deselectedIds.contains(it.id) }
}

class TrashQueueViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val deselectedIdsFlow = MutableStateFlow<Set<Long>>(emptySet())
    private val isDeletingFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TrashQueueUiState> = combine(
        repository.allMedia,
        repository.reviewsFlow,
        deselectedIdsFlow,
        isDeletingFlow,
        statusMessageFlow
    ) { allItems, reviews, deselected, deleting, message ->
        val staged = allItems
            .filter { reviews[it.id] == ReviewStatus.STAGED_TRASH }
            .sortedByDescending { it.sizeBytes }
        val validIds = staged.map { it.id }.toSet()
        TrashQueueUiState(
            stagedItems = staged,
            deselectedIds = deselected.intersect(validIds),
            isDeleting = deleting,
            statusMessage = message
        )
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrashQueueUiState()
    )

    fun toggleItemChecked(mediaId: Long) {
        val current = deselectedIdsFlow.value
        deselectedIdsFlow.value = if (current.contains(mediaId)) {
            current - mediaId
        } else {
            current + mediaId
        }
    }

    fun restoreUnchecked() {
        val toRestore = uiState.value.stagedItems
            .filter { uiState.value.deselectedIds.contains(it.id) }
            .map { it.id }
        if (toRestore.isEmpty()) return
        viewModelScope.launch {
            repository.unstageFromTrash(toRestore)
            deselectedIdsFlow.value = emptySet()
            statusMessageFlow.value = "Restored ${toRestore.size} item(s) out of Trash Queue"
        }
    }

    fun clearEntireQueue() {
        val allIds = uiState.value.stagedItems.map { it.id }
        if (allIds.isEmpty()) return
        viewModelScope.launch {
            repository.unstageFromTrash(allIds)
            deselectedIdsFlow.value = emptySet()
        }
    }

    fun setDeleting(deleting: Boolean) {
        isDeletingFlow.value = deleting
    }

    fun setStatusMessage(message: String?) {
        statusMessageFlow.value = message
    }

    fun onBatchDeleteSucceeded(deletedIds: List<Long>, alsoRestoreUnchecked: List<Long>) {
        viewModelScope.launch {
            isDeletingFlow.value = false
            repository.removeDeletedReviews(deletedIds + alsoRestoreUnchecked)
            deselectedIdsFlow.value = emptySet()
            repository.refreshMedia()
            statusMessageFlow.value = "Moved ${deletedIds.size} item(s) to system Trash"
        }
    }

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrashQueueViewModel(repository) as T
        }
    }
}
