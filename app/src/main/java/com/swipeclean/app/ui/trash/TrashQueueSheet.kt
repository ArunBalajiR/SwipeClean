package com.swipeclean.app.ui.trash

import android.app.Activity
import android.app.RecoverableSecurityException
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swipeclean.app.data.model.MediaItem
import com.swipeclean.app.data.model.MediaType
import com.swipeclean.app.ui.theme.SwipeColors
import com.swipeclean.app.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TrashQueueScreen(
    uiState: TrashQueueUiState,
    onClose: () -> Unit,
    onToggleChecked: (Long) -> Unit,
    onRestoreUnchecked: () -> Unit,
    onClearAll: () -> Unit,
    onSetDeleting: (Boolean) -> Unit,
    onStatusMessage: (String?) -> Unit,
    onDeleteSuccess: (deletedIds: List<Long>, restoreUncheckedIds: List<Long>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingDeleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var pendingRestoreIds by remember { mutableStateOf<List<Long>>(emptyList()) }

    val trashRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onDeleteSuccess(pendingDeleteIds, pendingRestoreIds)
        } else {
            onSetDeleting(false)
            onStatusMessage("Deletion cancelled. Files remain safely in queue.")
        }
        pendingDeleteIds = emptyList()
        pendingRestoreIds = emptyList()
    }

    val legacyRecoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onDeleteSuccess(pendingDeleteIds, pendingRestoreIds)
        } else {
            onSetDeleting(false)
        }
        pendingDeleteIds = emptyList()
        pendingRestoreIds = emptyList()
    }

    fun executeBatchDelete() {
        val selected = uiState.selectedItems
        if (selected.isEmpty() || uiState.isDeleting) return
        val uncheckedIds = uiState.stagedItems
            .filter { uiState.deselectedIds.contains(it.id) }
            .map { it.id }

        pendingDeleteIds = selected.map { it.id }
        pendingRestoreIds = uncheckedIds
        onSetDeleting(true)
        onStatusMessage(null)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val uris = selected.map { it.contentUri }
                val pendingIntent = MediaStore.createTrashRequest(
                    context.contentResolver,
                    uris,
                    true
                )
                trashRequestLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            } catch (e: Exception) {
                onSetDeleting(false)
                onStatusMessage("Unable to prepare trash request: ${e.localizedMessage ?: "error"}")
            }
        } else {
            // Android 10 (API 29) and below fallback
            scope.launch {
                val deleted = mutableListOf<Long>()
                var recoverableSender: android.content.IntentSender? = null
                withContext(Dispatchers.IO) {
                    for (item in selected) {
                        try {
                            val rows = context.contentResolver.delete(item.contentUri, null, null)
                            if (rows > 0) deleted.add(item.id)
                        } catch (sec: SecurityException) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                sec is RecoverableSecurityException
                            ) {
                                recoverableSender = sec.userAction.actionIntent.intentSender
                                break
                            }
                        }
                    }
                }
                if (recoverableSender != null) {
                    legacyRecoverableLauncher.launch(
                        IntentSenderRequest.Builder(recoverableSender!!).build()
                    )
                } else {
                    onDeleteSuccess(deleted, uncheckedIds)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SwipeColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Trash Queue",
                    tint = SwipeColors.TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trash Queue",
                    color = SwipeColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap any item to uncheck if swiped by mistake",
                    color = SwipeColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            if (uiState.stagedItems.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text("Keep All", color = SwipeColors.AccentBlue, fontSize = 13.sp)
                }
            }
        }

        uiState.statusMessage?.let { msg ->
            Surface(
                color = SwipeColors.SurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = msg,
                    color = SwipeColors.TextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (uiState.stagedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.RestoreFromTrash,
                        contentDescription = null,
                        tint = SwipeColors.TextSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Trash Queue is empty",
                        color = SwipeColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Swipe left on photos or videos to stage them here.",
                        color = SwipeColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = uiState.stagedItems,
                    key = { it.id }
                ) { item ->
                    val isChecked = !uiState.deselectedIds.contains(item.id)
                    TrashGridCell(
                        item = item,
                        isChecked = isChecked,
                        onToggle = { onToggleChecked(item.id) }
                    )
                }
            }
        }

        // Bottom Batch Action Bar
        if (uiState.stagedItems.isNotEmpty()) {
            Surface(
                color = SwipeColors.Surface,
                border = BorderStroke(1.dp, SwipeColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.uncheckedCount > 0) {
                        OutlinedButton(
                            onClick = onRestoreUnchecked,
                            border = BorderStroke(1.dp, SwipeColors.Border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Keep Unchecked (${uiState.uncheckedCount})",
                                color = SwipeColors.TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Button(
                        onClick = { executeBatchDelete() },
                        enabled = uiState.selectedCount > 0 && !uiState.isDeleting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SwipeColors.TrashRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (uiState.isDeleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirming...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val countText = if (uiState.selectedCount == 1) "1 item" else "${uiState.selectedCount} items"
                            Text(
                                text = "Delete All ($countText • ${FormatUtils.formatBytes(uiState.selectedBytes)})",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashGridCell(
    item: MediaItem,
    isChecked: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(SwipeColors.SurfaceElevated)
            .border(
                width = if (isChecked) 2.dp else 1.dp,
                color = if (isChecked) SwipeColors.TrashRed else SwipeColors.Border,
                shape = shape
            )
            .clickable(onClick = onToggle)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(item.contentUri)
                .size(320)
                .build(),
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isChecked) 1f else 0.45f)
        )

        if (item.mediaType == MediaType.VIDEO) {
            Icon(
                imageVector = Icons.Rounded.PlayCircleOutline,
                contentDescription = "Video",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
            )
        }

        // Size badge
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.68f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(5.dp)
        ) {
            Text(
                text = FormatUtils.formatBytes(item.sizeBytes),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }

        // Checkmark circle
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isChecked) SwipeColors.TrashRed else Color.Black.copy(alpha = 0.65f))
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isChecked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected for deletion",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
