package com.swipeclean.app.ui.components

import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.swipeclean.app.ui.theme.SwipeColors
import com.swipeclean.app.util.FormatUtils
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerCard(
    uri: Uri,
    initialWidth: Int,
    initialHeight: Int,
    initialDurationMs: Long,
    isActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    if (!isActive) {
        // Inactive background card: render preloaded video frame thumbnail with Coil
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(uri)
                    .size(1280)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {

    var videoWidth by remember(uri) { mutableIntStateOf(initialWidth) }
    var videoHeight by remember(uri) { mutableIntStateOf(initialHeight) }
    var durationMs by remember(uri) { mutableLongStateOf(initialDurationMs.coerceAtLeast(1L)) }
    var positionMs by remember(uri) { mutableLongStateOf(0L) }
    var isPlaying by remember(uri) { mutableStateOf(true) }
    var isSeeking by remember(uri) { mutableStateOf(false) }
    var scrubFraction by remember(uri) { mutableFloatStateOf(0f) }
    var firstFrameRendered by remember(uri) { mutableStateOf(false) }

    val exoPlayer = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = if (isMuted) 0f else 1f
            playWhenReady = true
            prepare()
        }
    }

    LaunchedEffect(isMuted, exoPlayer) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> if (isPlaying) exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(exoPlayer, isSeeking) {
        while (true) {
            if (!isSeeking) {
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            delay(80L)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Video frame backdrop until first frame renders so there is zero black flash
        if (!firstFrameRendered) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(uri)
                    .size(1280)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Uncropped fit TextureView so Compose graphicsLayer swipe rotation/translation is 60fps smooth
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleMute
                ),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }

            val aspect = if (videoWidth > 0 && videoHeight > 0) {
                videoWidth.toFloat() / videoHeight.toFloat()
            } else {
                9f / 16f
            }

            val (fitW, fitH) = if (containerW / containerH > aspect) {
                val h = containerH
                val w = h * aspect
                w to h
            } else {
                val w = containerW
                val h = w / aspect
                w to h
            }

            val fitWidthDp = with(density) { fitW.toDp() }
            val fitHeightDp = with(density) { fitH.toDp() }

            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also { tv ->
                        exoPlayer.setVideoTextureView(tv)
                    }
                },
                update = { tv ->
                    exoPlayer.setVideoTextureView(tv)
                },
                onRelease = { tv ->
                    exoPlayer.clearVideoTextureView(tv)
                },
                modifier = Modifier.size(width = fitWidthDp, height = fitHeightDp)
            )
        }

        // Tap-to-mute/unmute floating badge at top-right of video
        Surface(
            onClick = onToggleMute,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = if (isMuted) "Unmute video" else "Mute video",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isMuted) "Muted" else "Sound On",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Compact Video Scrubber Bar sitting cleanly above the metadata bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 14.dp, bottom = 68.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = {
                    if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                        isPlaying = false
                    } else {
                        exoPlayer.play()
                        isPlaying = true
                    }
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            val currentSlider = if (isSeeking) {
                scrubFraction
            } else {
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            }

            Slider(
                value = currentSlider,
                onValueChange = { value ->
                    isSeeking = true
                    scrubFraction = value
                },
                onValueChangeFinished = {
                    val targetMs = (scrubFraction * durationMs).toLong()
                    exoPlayer.seekTo(targetMs)
                    positionMs = targetMs
                    isSeeking = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = SwipeColors.AccentBlue,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
            )

            Text(
                text = "${FormatUtils.formatDuration(if (isSeeking) (scrubFraction * durationMs).toLong() else positionMs)} / ${FormatUtils.formatDuration(durationMs)}",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
    }
}
