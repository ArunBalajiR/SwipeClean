package com.swipeclean.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.swipeclean.app.data.model.DeckSelection
import com.swipeclean.app.ui.deck.SwipeDeckScreen
import com.swipeclean.app.ui.deck.SwipeDeckViewModel
import com.swipeclean.app.ui.home.HomeScreen
import com.swipeclean.app.ui.home.HomeViewModel
import com.swipeclean.app.ui.theme.SwipeCleanTheme
import com.swipeclean.app.ui.trash.TrashQueueScreen
import com.swipeclean.app.ui.trash.TrashQueueViewModel
import com.swipeclean.app.util.MediaAccessLevel
import com.swipeclean.app.util.PermissionHelper

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val repository = (application as SwipeCleanApp).mediaRepository

        setContent {
            SwipeCleanTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(repository)
                )
                val deckViewModel: SwipeDeckViewModel = viewModel(
                    factory = SwipeDeckViewModel.Factory(repository)
                )
                val trashViewModel: TrashQueueViewModel = viewModel(
                    factory = TrashQueueViewModel.Factory(repository)
                )

                var accessLevel by remember {
                    mutableStateOf(PermissionHelper.getAccessLevel(context))
                }
                var activeDeck by remember { mutableStateOf<DeckSelection?>(null) }
                var showTrashQueue by remember { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    accessLevel = PermissionHelper.getAccessLevel(context)
                    if (accessLevel != MediaAccessLevel.NONE) {
                        homeViewModel.refresh()
                    }
                }

                // Request permissions on first launch if not granted, and scan media
                LaunchedEffect(Unit) {
                    accessLevel = PermissionHelper.getAccessLevel(context)
                    if (accessLevel == MediaAccessLevel.NONE) {
                        permissionLauncher.launch(PermissionHelper.requiredPermissions())
                    } else {
                        homeViewModel.refresh()
                    }
                }

                // Re-check permissions & external MediaStore changes on resume
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val newLevel = PermissionHelper.getAccessLevel(context)
                            if (newLevel != accessLevel) {
                                accessLevel = newLevel
                                if (newLevel != MediaAccessLevel.NONE) {
                                    homeViewModel.refresh()
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                val deckState by deckViewModel.uiState.collectAsStateWithLifecycle()
                val trashState by trashViewModel.uiState.collectAsStateWithLifecycle()

                when {
                    showTrashQueue -> {
                        TrashQueueScreen(
                            uiState = trashState,
                            onClose = {
                                showTrashQueue = false
                                deckViewModel.syncAfterTrashChanged()
                            },
                            onToggleChecked = { trashViewModel.toggleItemChecked(it) },
                            onRestoreUnchecked = {
                                trashViewModel.restoreUnchecked()
                                deckViewModel.syncAfterTrashChanged()
                            },
                            onClearAll = {
                                trashViewModel.clearEntireQueue()
                                deckViewModel.syncAfterTrashChanged()
                            },
                            onSetDeleting = { trashViewModel.setDeleting(it) },
                            onStatusMessage = { trashViewModel.setStatusMessage(it) },
                            onDeleteSuccess = { deletedIds, restoreIds ->
                                trashViewModel.onBatchDeleteSucceeded(deletedIds, restoreIds)
                                deckViewModel.syncAfterTrashChanged()
                            }
                        )
                    }

                    activeDeck != null -> {
                        SwipeDeckScreen(
                            uiState = deckState,
                            onBack = { activeDeck = null },
                            onSwipeRightKeep = { deckViewModel.swipeRightKeep() },
                            onSwipeLeftTrash = { deckViewModel.swipeLeftTrash() },
                            onUndo = { deckViewModel.undo() },
                            onToggleMute = { deckViewModel.toggleMute() },
                            onToggleLargestFirst = { deckViewModel.toggleLargestFirst() },
                            onResetProgress = { deckViewModel.resetCurrentDeckProgress() },
                            onOpenTrashQueue = { showTrashQueue = true }
                        )
                    }

                    else -> {
                        HomeScreen(
                            uiState = homeState,
                            accessLevel = accessLevel,
                            onRequestPermissions = {
                                permissionLauncher.launch(PermissionHelper.requiredPermissions())
                            },
                            onSelectTab = { homeViewModel.selectTab(it) },
                            onToggleLargestFirst = { homeViewModel.toggleLargestFirst() },
                            onRefresh = { homeViewModel.refresh() },
                            onOpenDeck = { selection ->
                                activeDeck = selection
                                deckViewModel.openDeck(selection)
                            },
                            onResetProgress = { sourceType, key ->
                                homeViewModel.resetProgress(sourceType, key)
                            },
                            onOpenTrashQueue = { showTrashQueue = true }
                        )
                    }
                }
            }
        }
    }
}
