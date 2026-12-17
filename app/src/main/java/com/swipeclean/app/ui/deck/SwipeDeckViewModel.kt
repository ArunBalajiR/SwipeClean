package com.swipeclean.app.ui.deck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.model.DeckSelection
import com.swipeclean.app.data.model.MediaItem
import com.swipeclean.app.data.model.ReviewStatus
import com.swipeclean.app.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UndoEntry(
    val item: MediaItem,
    val previousStatus: ReviewStatus?
)

data class DeckUiState(
    val selection: DeckSelection? = null,
    val queue: List<MediaItem> = emptyList(),
    val totalInBucket: Int = 0,
    val canUndo: Boolean = false,
    val isMuted: Boolean = true,
    val trashQueueCount: Int = 0,
    val trashQueueBytes: Long = 0L
)

class SwipeDeckViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val selectionFlow = MutableStateFlow<DeckSelection?>(null)
    private val queueFlow = MutableStateFlow<List<MediaItem>>(emptyList())
    private val undoStack = ArrayDeque<UndoEntry>()
    private val canUndoFlow = MutableStateFlow(false)
    private val isMutedFlow = MutableStateFlow(true)

    val uiState: StateFlow<DeckUiState> = combine(
        selectionFlow,
        queueFlow,
        repository.allMedia,
        repository.reviewsFlow,
        combine(canUndoFlow, isMutedFlow) { canUndo, muted -> canUndo to muted }
    ) { selection, queue, allItems, reviews, (canUndo, muted) ->
        val stagedTrash = allItems.filter { reviews[it.id] == ReviewStatus.STAGED_TRASH }
        val totalBucket = if (selection != null) {
            repository.getBucketTotalCount(selection, allItems)
        } else 0

        DeckUiState(
            selection = selection,
            queue = queue,
            totalInBucket = totalBucket,
            canUndo = canUndo,
            isMuted = muted,
            trashQueueCount = stagedTrash.size,
            trashQueueBytes = stagedTrash.sumOf { it.sizeBytes }
        )
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeckUiState()
    )

    fun openDeck(selection: DeckSelection) {
        selectionFlow.value = selection
        undoStack.clear()
        canUndoFlow.value = false
        viewModelScope.launch {
            val allItems = repository.allMedia.value
            val reviews = repository.reviewsFlow.first()
            queueFlow.value = withContext(Dispatchers.Default) {
                repository.getDeckItems(selection, allItems, reviews)
            }
        }
    }

    fun toggleLargestFirst() {
        val currentSelection = selectionFlow.value ?: return
        val updated = currentSelection.copy(largestFirst = !currentSelection.largestFirst)
        selectionFlow.value = updated
        val currentQueue = queueFlow.value
        viewModelScope.launch {
            queueFlow.value = withContext(Dispatchers.Default) {
                if (updated.largestFirst) {
                    currentQueue.sortedByDescending { it.sizeBytes }
                } else {
                    currentQueue.sortedByDescending { it.dateTakenMillis }
                }
            }
        }
    }

    fun swipeRightKeep() {
        commitSwipe(ReviewStatus.KEPT)
    }

    fun swipeLeftTrash() {
        commitSwipe(ReviewStatus.STAGED_TRASH)
    }

    private fun commitSwipe(status: ReviewStatus) {
        val current = queueFlow.value
        val topItem = current.firstOrNull() ?: return
        queueFlow.value = current.drop(1)
        undoStack.addLast(UndoEntry(item = topItem, previousStatus = null))
        canUndoFlow.value = true

        viewModelScope.launch {
            repository.markReviewed(topItem.id, status)
        }
    }

    fun undo() {
        val entry = undoStack.removeLastOrNull() ?: return
        canUndoFlow.value = undoStack.isNotEmpty()
        queueFlow.value = listOf(entry.item) + queueFlow.value

        viewModelScope.launch {
            repository.undoReview(entry.item.id, entry.previousStatus)
        }
    }

    fun toggleMute() {
        isMutedFlow.value = !isMutedFlow.value
    }

    fun resetCurrentDeckProgress() {
        val selection = selectionFlow.value ?: return
        undoStack.clear()
        canUndoFlow.value = false
        viewModelScope.launch {
            repository.resetBucketProgress(selection.sourceType, selection.key)
            val allItems = repository.allMedia.value
            val reviews = repository.reviewsFlow.first()
            queueFlow.value = withContext(Dispatchers.Default) {
                repository.getDeckItems(selection, allItems, reviews)
            }
        }
    }

    fun syncAfterTrashChanged() {
        val selection = selectionFlow.value ?: return
        viewModelScope.launch {
            val allItems = repository.allMedia.value
            val reviews = repository.reviewsFlow.first()
            val (refreshed, existingIds) = withContext(Dispatchers.Default) {
                repository.getDeckItems(selection, allItems, reviews) to allItems.map { it.id }.toSet()
            }
            queueFlow.value = refreshed
            // Prune deleted items from undo stack
            val validUndo = undoStack.filter { existingIds.contains(it.item.id) }
            undoStack.clear()
            undoStack.addAll(validUndo)
            canUndoFlow.value = undoStack.isNotEmpty()
        }
    }

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SwipeDeckViewModel(repository) as T
        }
    }
}
