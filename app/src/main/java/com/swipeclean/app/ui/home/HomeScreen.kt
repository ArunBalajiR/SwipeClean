package com.swipeclean.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swipeclean.app.data.model.DeckSelection
import com.swipeclean.app.data.model.DeckSourceType
import com.swipeclean.app.data.model.MediaGroup
import com.swipeclean.app.ui.components.TrashQueuePill
import com.swipeclean.app.ui.theme.SwipeColors
import com.swipeclean.app.util.FormatUtils
import com.swipeclean.app.util.MediaAccessLevel

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    accessLevel: MediaAccessLevel,
    onRequestPermissions: () -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onToggleLargestFirst: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDeck: (DeckSelection) -> Unit,
    onResetProgress: (DeckSourceType, String) -> Unit,
    onOpenTrashQueue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SwipeColors.Background)
            .statusBarsPadding()
    ) {
        if (accessLevel == MediaAccessLevel.NONE) {
            PermissionGate(
                onRequestPermissions = onRequestPermissions,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SwipeClean",
                        color = SwipeColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${uiState.totalItemCount} media • ${FormatUtils.formatBytes(uiState.totalSizeBytes)} • ${uiState.totalUnreviewedCount} left",
                        color = SwipeColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !uiState.isScanning
                ) {
                    if (uiState.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = SwipeColors.AccentBlue
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan device",
                            tint = SwipeColors.TextSecondary
                        )
                    }
                }
            }

            if (accessLevel == MediaAccessLevel.PARTIAL_SELECTED) {
                Surface(
                    color = SwipeColors.AccentAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SwipeColors.AccentAmber.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Partial media access active. Grant full access to clean every folder.",
                            color = SwipeColors.TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRequestPermissions) {
                            Text("Allow All", color = SwipeColors.AccentAmber, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Compact Tabs + Largest Files First Chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactTabButton(
                    selected = uiState.selectedTab == HomeTab.BY_MONTH,
                    label = "By Month",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = { onSelectTab(HomeTab.BY_MONTH) },
                    modifier = Modifier.weight(1f)
                )
                CompactTabButton(
                    selected = uiState.selectedTab == HomeTab.BY_FOLDER,
                    label = "By Folder",
                    icon = Icons.Rounded.Folder,
                    onClick = { onSelectTab(HomeTab.BY_FOLDER) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilterChip(
                    selected = uiState.largestFirst,
                    onClick = onToggleLargestFirst,
                    label = {
                        Text(
                            text = "Largest Files First",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SwipeColors.Surface,
                        labelColor = SwipeColors.TextSecondary,
                        iconColor = SwipeColors.TextSecondary,
                        selectedContainerColor = SwipeColors.AccentBlue.copy(alpha = 0.22f),
                        selectedLabelColor = SwipeColors.TextPrimary,
                        selectedLeadingIconColor = SwipeColors.AccentBlue
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = uiState.largestFirst,
                        borderColor = SwipeColors.Border,
                        selectedBorderColor = SwipeColors.AccentBlue.copy(alpha = 0.7f)
                    )
                )

                Text(
                    text = if (uiState.selectedTab == HomeTab.BY_FOLDER) {
                        "${uiState.folderGroups.size} folders • by size"
                    } else {
                        "${uiState.monthGroups.size} months"
                    },
                    color = SwipeColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            val currentList = if (uiState.selectedTab == HomeTab.BY_MONTH) {
                uiState.monthGroups
            } else {
                uiState.folderGroups
            }

            if (!uiState.isScanning && currentList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No photos or videos found on device.",
                        color = SwipeColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.largestFirst && uiState.totalUnreviewedCount > 0) {
                        item(key = "all_largest_banner") {
                            LargestAllQuickCard(
                                unreviewedCount = uiState.totalUnreviewedCount,
                                unreviewedBytes = uiState.totalUnreviewedBytes,
                                onClick = {
                                    onOpenDeck(
                                        DeckSelection(
                                            sourceType = DeckSourceType.ALL_LARGEST,
                                            key = "ALL_LARGEST",
                                            title = "Largest Files First",
                                            largestFirst = true
                                        )
                                    )
                                }
                            )
                        }
                    }

                    items(
                        items = currentList,
                        key = { "${it.isMonth}_${it.id}" }
                    ) { group ->
                        val sourceType = if (group.isMonth) DeckSourceType.MONTH else DeckSourceType.FOLDER
                        GroupCard(
                            group = group,
                            onClick = {
                                onOpenDeck(
                                    DeckSelection(
                                        sourceType = sourceType,
                                        key = group.id,
                                        title = group.title,
                                        largestFirst = uiState.largestFirst
                                    )
                                )
                            },
                            onResetProgress = {
                                onResetProgress(sourceType, group.id)
                            }
                        )
                    }
                }
            }
        }

        // Persistent Trash Queue Pill in bottom thumb zone
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
        ) {
            TrashQueuePill(
                count = uiState.trashQueueCount,
                totalBytes = uiState.trashQueueBytes,
                onClick = onOpenTrashQueue
            )
        }
        }
    }
}

@Composable
private fun CompactTabButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SwipeColors.SurfaceElevated else SwipeColors.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) SwipeColors.AccentBlue.copy(alpha = 0.7f) else SwipeColors.Border
        ),
        modifier = modifier.height(40.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) SwipeColors.AccentBlue else SwipeColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) SwipeColors.TextPrimary else SwipeColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LargestAllQuickCard(
    unreviewedCount: Int,
    unreviewedBytes: Long,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SwipeColors.AccentBlue.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, SwipeColors.AccentBlue.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SwipeColors.AccentBlue.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = SwipeColors.AccentBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Clean Biggest Files Across Device",
                    color = SwipeColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$unreviewedCount unreviewed • ${FormatUtils.formatBytes(unreviewedBytes)} to clear fast",
                    color = SwipeColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun GroupCard(
    group: MediaGroup,
    onClick: () -> Unit,
    onResetProgress: () -> Unit
) {
    val context = LocalContext.current
    val isDone = group.unreviewedCount == 0 && group.totalCount > 0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SwipeColors.Surface,
        border = BorderStroke(1.dp, SwipeColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact square thumbnail
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SwipeColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (group.previewUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(group.previewUri)
                            .size(160)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = SwipeColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = group.title,
                        color = SwipeColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatBytes(group.totalSizeBytes),
                        color = if (group.isMonth) SwipeColors.TextSecondary else SwipeColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (group.isMonth) {
                            "${group.totalCount} items • ${FormatUtils.formatBytes(group.totalSizeBytes)}"
                        } else {
                            group.subtitle
                        },
                        color = SwipeColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    if (isDone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Reviewed",
                                tint = SwipeColors.KeepGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Done",
                                color = SwipeColors.KeepGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Text(
                            text = "${group.reviewedCount}/${group.totalCount}",
                            color = SwipeColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { group.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = if (isDone) SwipeColors.KeepGreen else SwipeColors.AccentBlue,
                    trackColor = SwipeColors.SurfaceElevated,
                    strokeCap = StrokeCap.Round
                )
            }

            if (group.reviewedCount > 0) {
                IconButton(
                    onClick = onResetProgress,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = "Reset progress",
                        tint = SwipeColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionGate(
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SwipeColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = SwipeColors.AccentBlue,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Access Photos & Videos",
            color = SwipeColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "SwipeClean runs 100% offline with zero network permissions. Allow media access to index Camera, WhatsApp, Screenshots, and Downloads.",
            color = SwipeColors.TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRequestPermissions,
            colors = ButtonDefaults.buttonColors(
                containerColor = SwipeColors.AccentBlue,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Grant Media Access", fontWeight = FontWeight.SemiBold)
        }
    }
}
