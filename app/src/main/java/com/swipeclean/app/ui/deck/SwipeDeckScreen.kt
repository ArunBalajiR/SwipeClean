package com.swipeclean.app.ui.deck

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.swipeclean.app.data.model.DeckSourceType
import com.swipeclean.app.data.model.MediaItem
import com.swipeclean.app.data.model.MediaType
import com.swipeclean.app.ui.components.TrashQueuePill
import com.swipeclean.app.ui.components.VideoPlayerCard
import com.swipeclean.app.ui.theme.SwipeColors
import com.swipeclean.app.util.FormatUtils
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SwipeDeckScreen(
    uiState: DeckUiState,
    onBack: () -> Unit,
    onSwipeRightKeep: () -> Unit,
    onSwipeLeftTrash: () -> Unit,
    onUndo: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLargestFirst: () -> Unit,
    onResetProgress: () -> Unit,
    onOpenTrashQueue: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val queue = uiState.queue
    val topItem = queue.firstOrNull()

    // Preload next 4 items in Coil memory cache so swiping never stutters
    LaunchedEffect(topItem?.id, queue.size) {
        val loader = context.imageLoader
        queue.drop(1).take(4).forEach { nextItem ->
            loader.enqueue(
                ImageRequest.Builder(context)
                    .data(nextItem.contentUri)
                    .size(1440)
                    .build()
            )
        }
    }

    val offsetX = remember(topItem?.id) { Animatable(0f) }
    val offsetY = remember(topItem?.id) { Animatable(0f) }
    var isAnimatingOut by remember(topItem?.id) { mutableStateOf(false) }

    fun triggerFlyOut(keep: Boolean, containerWidthPx: Float) {
        if (topItem == null || isAnimatingOut) return
        isAnimatingOut = true
        val targetX = if (keep) containerWidthPx * 1.45f else -containerWidthPx * 1.45f
        scope.launch {
            offsetX.animateTo(
                targetValue = targetX,
                animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing)
            )
            if (keep) onSwipeRightKeep() else onSwipeLeftTrash()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SwipeColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Compact Deck Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = SwipeColors.TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.selection?.title ?: "Review",
                    color = SwipeColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${queue.size} unreviewed • ${uiState.totalInBucket} total",
                    color = SwipeColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            if (uiState.selection?.sourceType != DeckSourceType.ALL_LARGEST) {
                val largestActive = uiState.selection?.largestFirst == true
                IconButton(onClick = onToggleLargestFirst) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = "Sort largest files first",
                        tint = if (largestActive) SwipeColors.AccentBlue else SwipeColors.TextSecondary
                    )
                }
            }

            IconButton(onClick = onResetProgress) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Reset progress",
                    tint = SwipeColors.TextSecondary
                )
            }
        }

        // Main Card Deck Area
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val thresholdDpPx = with(density) { 72.dp.toPx() }
            val swipeThresholdPx = minOf(widthPx * 0.22f, thresholdDpPx)

            if (queue.isEmpty()) {
                EmptyDeckState(
                    trashQueueCount = uiState.trashQueueCount,
                    trashQueueBytes = uiState.trashQueueBytes,
                    onResetProgress = onResetProgress,
                    onOpenTrashQueue = onOpenTrashQueue,
                    onBack = onBack
                )
            } else {
                // Keep gesture detector on a stationary container outside graphicsLayer
                // so card translation/rotation never distorts pointer coordinates or velocity.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(topItem?.id, swipeThresholdPx, widthPx) {
                            val velocityTracker = VelocityTracker()
                            var dragX = 0f
                            var dragY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    if (isAnimatingOut) return@detectDragGestures
                                    velocityTracker.resetTracking()
                                    dragX = offsetX.value
                                    dragY = offsetY.value
                                    scope.launch {
                                        offsetX.stop()
                                        offsetY.stop()
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (isAnimatingOut) return@detectDragGestures
                                    change.consume()
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        change.position
                                    )
                                    dragX += dragAmount.x
                                    dragY += dragAmount.y
                                    val snapX = dragX
                                    val snapY = dragY
                                    scope.launch {
                                        offsetX.snapTo(snapX)
                                        offsetY.snapTo(snapY)
                                    }
                                },
                                onDragEnd = {
                                    if (isAnimatingOut) return@detectDragGestures
                                    val velocityX = velocityTracker.calculateVelocity().x
                                    val minFlickDistancePx = with(density) { 18.dp.toPx() }
                                    val shouldKeep = dragX >= swipeThresholdPx ||
                                        (velocityX > 450f && dragX > minFlickDistancePx)
                                    val shouldTrash = dragX <= -swipeThresholdPx ||
                                        (velocityX < -450f && dragX < -minFlickDistancePx)

                                    when {
                                        shouldKeep -> triggerFlyOut(keep = true, containerWidthPx = widthPx)
                                        shouldTrash -> triggerFlyOut(keep = false, containerWidthPx = widthPx)
                                        else -> {
                                            scope.launch {
                                                launch {
                                                    offsetX.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    )
                                                }
                                                launch {
                                                    offsetY.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    if (!isAnimatingOut) {
                                        scope.launch {
                                            launch { offsetX.animateTo(0f) }
                                            launch { offsetY.animateTo(0f) }
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    val visibleCards = queue.take(2).reversed()
                    visibleCards.forEach { item ->
                        val isTop = item.id == topItem?.id
                        key(item.id) {
                            if (isTop) {
                                val dragFraction = (offsetX.value / swipeThresholdPx).coerceIn(-1f, 1f)
                                SwipeableMediaCard(
                                    item = item,
                                    isActive = true,
                                    isMuted = uiState.isMuted,
                                    onToggleMute = onToggleMute,
                                    dragFraction = dragFraction,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationX = offsetX.value
                                            translationY = offsetY.value * 0.35f
                                            rotationZ = (offsetX.value / widthPx) * 14f
                                        }
                                )
                            } else {
                                // Underlying card scales smoothly into focus as top card is dragged
                                val reveal = abs(offsetX.value / swipeThresholdPx).coerceIn(0f, 1f)
                                val scale = 0.94f + (0.06f * reveal)
                                val alpha = 0.65f + (0.35f * reveal)
                                SwipeableMediaCard(
                                    item = item,
                                    isActive = false,
                                    isMuted = true,
                                    onToggleMute = {},
                                    dragFraction = 0f,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            this.alpha = alpha
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // Single-handed Thumb Action Bar + Persistent Trash Queue Pill below deck
            if (queue.isNotEmpty()) {
                // Keep widthPx captured for bottom button actions
                LaunchedEffect(Unit) { /* widthPx bound below */ }
            }
        }

        // Bottom Single-Handed Controls & Persistent Trash Queue Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (queue.isNotEmpty()) {
                val screenWidthPx = with(LocalDensity.current) {
                    LocalContext.current.resources.displayMetrics.widthPixels.toFloat()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Trash (Swipe Left)
                    Surface(
                        onClick = { triggerFlyOut(keep = false, containerWidthPx = screenWidthPx) },
                        shape = CircleShape,
                        color = SwipeColors.TrashRed.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SwipeColors.TrashRed.copy(alpha = 0.5f)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Move to Trash Queue",
                                tint = SwipeColors.TrashRed,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Undo
                    Surface(
                        onClick = onUndo,
                        enabled = uiState.canUndo && !isAnimatingOut,
                        shape = CircleShape,
                        color = SwipeColors.SurfaceElevated,
                        border = BorderStroke(1.dp, SwipeColors.Border),
                        modifier = Modifier
                            .size(46.dp)
                            .alpha(if (uiState.canUndo) 1f else 0.4f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo last swipe",
                                tint = SwipeColors.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Keep (Swipe Right)
                    Surface(
                        onClick = { triggerFlyOut(keep = true, containerWidthPx = screenWidthPx) },
                        shape = CircleShape,
                        color = SwipeColors.KeepGreen.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SwipeColors.KeepGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Keep media",
                                tint = SwipeColors.KeepGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            TrashQueuePill(
                count = uiState.trashQueueCount,
                totalBytes = uiState.trashQueueBytes,
                onClick = onOpenTrashQueue
            )
        }
    }
}

@Composable
private fun SwipeableMediaCard(
    item: MediaItem,
    isActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    dragFraction: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)

    val borderColor = when {
        dragFraction > 0.08f -> SwipeColors.KeepGreen.copy(alpha = abs(dragFraction).coerceIn(0f, 1f))
        dragFraction < -0.08f -> SwipeColors.TrashRed.copy(alpha = abs(dragFraction).coerceIn(0f, 1f))
        else -> SwipeColors.Border
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(width = 1.5.dp, color = borderColor, shape = shape)
    ) {
        if (item.mediaType == MediaType.VIDEO) {
            VideoPlayerCard(
                uri = item.contentUri,
                initialWidth = item.width,
                initialHeight = item.height,
                initialDurationMs = item.durationMillis,
                isActive = isActive,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.contentUri)
                    .size(1440)
                    .build(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle bottom gradient scrim so metadata stays legible on bright photos
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
        )

        // Compact Metadata Bar (size, date taken, source folder badge)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Text(
                    text = item.folderName,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "${FormatUtils.formatBytes(item.sizeBytes)} • ${FormatUtils.formatDate(item.dateTakenMillis)}",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }

        // Swipe Status Stamps (KEEP / TRASH)
        if (dragFraction > 0.08f) {
            SwipeBadge(
                text = "KEEP",
                color = SwipeColors.KeepGreen,
                alpha = abs(dragFraction).coerceIn(0f, 1f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp)
            )
        } else if (dragFraction < -0.08f) {
            SwipeBadge(
                text = "TRASH",
                color = SwipeColors.TrashRed,
                alpha = abs(dragFraction).coerceIn(0f, 1f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
            )
        }
    }
}

@Composable
private fun SwipeBadge(
    text: String,
    color: Color,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.65f * alpha),
        border = BorderStroke(2.dp, color.copy(alpha = alpha)),
        modifier = modifier.alpha(alpha)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (text == "KEEP") Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                color = color,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun EmptyDeckState(
    trashQueueCount: Int,
    trashQueueBytes: Long,
    onResetProgress: () -> Unit,
    onOpenTrashQueue: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 28.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircleOutline,
            contentDescription = null,
            tint = SwipeColors.KeepGreen,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "All Caught Up!",
            color = SwipeColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Every item in this deck has been reviewed.",
            color = SwipeColors.TextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (trashQueueCount > 0) {
            Button(
                onClick = onOpenTrashQueue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SwipeColors.TrashRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Review Trash Queue ($trashQueueCount • ${FormatUtils.formatBytes(trashQueueBytes)})")
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onResetProgress,
                border = BorderStroke(1.dp, SwipeColors.Border),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Reset Progress", color = SwipeColors.TextPrimary)
            }
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SwipeColors.SurfaceElevated,
                    contentColor = SwipeColors.TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Back to Folders")
            }
        }
    }
}
