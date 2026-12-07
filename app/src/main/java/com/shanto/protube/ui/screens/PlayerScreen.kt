package com.shanto.protube.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoDetails
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.download.DownloadWorker
import com.shanto.protube.player.PlaybackController
import com.shanto.protube.ui.components.CompactVideoRow
import com.shanto.protube.ui.components.ErrorRetryView
import com.shanto.protube.ui.components.formatCompactCount
import com.shanto.protube.ui.components.formatTimeMs
import com.shanto.protube.ui.components.shareVideoUrl
import com.shanto.protube.ui.strings.LocalAppStrings
import com.shanto.protube.ui.theme.ProTubeGold
import com.shanto.protube.ui.theme.ProTubeRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    playbackController: PlaybackController,
    libraryRepository: LibraryRepository,
    inPictureInPicture: Boolean,
    onEnterPip: () -> Unit,
    onMinimize: () -> Unit,
    onChannelClick: (String) -> Unit,
    onAddToPlaylistClick: (VideoItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val currentVideo by playbackController.currentVideo.collectAsStateWithLifecycle()
    val detailsState by playbackController.videoDetailsState.collectAsStateWithLifecycle()
    val selectedQuality by playbackController.selectedQuality.collectAsStateWithLifecycle()
    val playbackSpeed by playbackController.playbackSpeed.collectAsStateWithLifecycle()
    val isAudioOnly by playbackController.isAudioOnly.collectAsStateWithLifecycle()
    val isPlaying by playbackController.isPlaying.collectAsStateWithLifecycle()
    val isBuffering by playbackController.isBuffering.collectAsStateWithLifecycle()
    val currentPositionMs by playbackController.currentPositionMs.collectAsStateWithLifecycle()
    val durationMs by playbackController.durationMs.collectAsStateWithLifecycle()

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var descriptionExpanded by remember { mutableStateOf(false) }

    // Auto-hide controls after 3.5 seconds while playing
    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(700L)
            doubleTapHint = null
        }
    }

    // Handle fullscreen orientation and system bars
    LaunchedEffect(isFullscreen) {
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            if (isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onMinimize()
        }
    }

    val video = currentVideo ?: return

    val isLiked by libraryRepository.observeIsLiked(video.url)
        .collectAsStateWithLifecycle(initialValue = false)
    val isWatchLater by libraryRepository.observeIsWatchLater(video.url)
        .collectAsStateWithLifecycle(initialValue = false)
    val isSubscribed by libraryRepository.observeIsSubscribed(video.channelUrl)
        .collectAsStateWithLifecycle(initialValue = false)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .let { if (!isFullscreen && !inPictureInPicture) it.statusBarsPadding() else it },
    ) {
        // Video Player Surface Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let {
                    if (isFullscreen || inPictureInPicture) it.fillMaxSize() else it.aspectRatio(16f / 9f)
                }
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                playbackController.seekBy(-10_000L)
                                doubleTapHint = "-10s"
                            } else {
                                playbackController.seekBy(10_000L)
                                doubleTapHint = "+10s"
                            }
                        },
                    )
                },
        ) {
            val exoPlayer = playbackController.getExoPlayer()
            if (exoPlayer != null && !isAudioOnly) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player != exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Audio-only artwork cover or placeholder while loading player
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isAudioOnly) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = strings.audioOnly,
                                tint = ProTubeRed,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.audioOnly,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (isBuffering && !inPictureInPicture) {
                CircularProgressIndicator(
                    color = ProTubeRed,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            // Double-tap seek indicator
            androidx.compose.animation.AnimatedVisibility(
                visible = doubleTapHint != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (doubleTapHint == "-10s") Icons.Default.FastRewind else Icons.Default.FastForward,
                            contentDescription = null,
                            tint = Color.White,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = doubleTapHint.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Player Overlay Controls
            if (!inPictureInPicture) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        // Top bar inside player
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (isFullscreen) isFullscreen = false else onMinimize()
                                },
                                modifier = Modifier.testTag("player_minimize_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Minimize",
                                    tint = Color.White,
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            // Audio only toggle
                            IconButton(
                                onClick = { playbackController.toggleAudioOnly() },
                                modifier = Modifier.testTag("player_audio_only_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = strings.audioOnly,
                                    tint = if (isAudioOnly) ProTubeGold else Color.White,
                                )
                            }

                            // Speed selector
                            Box {
                                IconButton(
                                    onClick = { showSpeedMenu = true },
                                    modifier = Modifier.testTag("player_speed_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = strings.speed,
                                        tint = Color.White,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSpeedMenu,
                                    onDismissRequest = { showSpeedMenu = false },
                                ) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${speed}x",
                                                    fontWeight = if (playbackSpeed == speed) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (playbackSpeed == speed) ProTubeRed else MaterialTheme.colorScheme.onSurface,
                                                )
                                            },
                                            onClick = {
                                                playbackController.setPlaybackSpeed(speed)
                                                showSpeedMenu = false
                                            },
                                        )
                                    }
                                }
                            }

                            // Quality selector
                            val qualities = (detailsState as? UiState.Success)?.data?.qualities.orEmpty()
                            if (qualities.isNotEmpty()) {
                                Box {
                                    IconButton(
                                        onClick = { showQualityMenu = true },
                                        modifier = Modifier.testTag("player_quality_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.HighQuality,
                                            contentDescription = strings.quality,
                                            tint = Color.White,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showQualityMenu,
                                        onDismissRequest = { showQualityMenu = false },
                                    ) {
                                        qualities.forEach { option ->
                                            val isSelected = selectedQuality?.id == option.id
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = option.label,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) ProTubeRed else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                },
                                                onClick = {
                                                    playbackController.selectQuality(option)
                                                    showQualityMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // PiP button
                            IconButton(
                                onClick = onEnterPip,
                                modifier = Modifier.testTag("player_pip_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureInPictureAlt,
                                    contentDescription = strings.pipMode,
                                    tint = Color.White,
                                )
                            }
                        }

                        // Center transport buttons
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { playbackController.playPrevious() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            IconButton(
                                onClick = { playbackController.togglePlayPause() },
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(ProTubeRed.copy(alpha = 0.90f))
                                    .testTag("player_play_pause_button"),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play or Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            IconButton(
                                onClick = { playbackController.playNext() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        // Bottom scrubber & fullscreen button
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${formatTimeMs(currentPositionMs)} / ${formatTimeMs(durationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                if (selectedQuality != null) {
                                    Text(
                                        text = "${selectedQuality!!.label} • ${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                IconButton(
                                    onClick = { isFullscreen = !isFullscreen },
                                    modifier = Modifier.testTag("player_fullscreen_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = strings.fullscreen,
                                        tint = Color.White,
                                    )
                                }
                            }

                            Slider(
                                value = if (durationMs > 0) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                                onValueChange = { frac ->
                                    if (durationMs > 0) {
                                        playbackController.seekTo((frac * durationMs).toLong())
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = ProTubeRed,
                                    activeTrackColor = ProTubeRed,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier.height(24.dp),
                            )
                        }
                    }
                }
            }
        }

        // Everything below player (hidden in fullscreen and PiP)
        if (!isFullscreen && !inPictureInPicture) {
            when (val state = detailsState) {
                is UiState.Error -> {
                    ErrorRetryView(
                        message = state.message,
                        onRetry = { playbackController.retryCurrentVideo() },
                    )
                }
                else -> {
                    val details = (state as? UiState.Success)?.data
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 32.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item {
                            PlayerMetadataSection(
                                video = details?.video ?: video,
                                details = details,
                                isLiked = isLiked,
                                isWatchLater = isWatchLater,
                                isSubscribed = isSubscribed,
                                descriptionExpanded = descriptionExpanded,
                                onToggleDescription = { descriptionExpanded = !descriptionExpanded },
                                onLikeClick = {
                                    scope.launch { libraryRepository.toggleLiked(video, isLiked) }
                                },
                                onWatchLaterClick = {
                                    scope.launch {
                                        libraryRepository.toggleWatchLater(video, isWatchLater)
                                        val msg = if (isWatchLater) strings.removedFromWatchLater else strings.addedToWatchLater
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onShareClick = { shareVideoUrl(context, video.title, video.url) },
                                onDownloadClick = { showDownloadDialog = true },
                                onAddToPlaylistClick = { onAddToPlaylistClick(video) },
                                onSubscribeClick = {
                                    if (video.channelUrl.isNotBlank()) {
                                        scope.launch {
                                            libraryRepository.toggleSubscription(
                                                channelUrl = video.channelUrl,
                                                channelName = details?.video?.channelName ?: video.channelName,
                                                avatarUrl = details?.channelAvatarUrl ?: video.channelAvatarUrl,
                                                subscriberCount = details?.subscriberCount ?: -1L,
                                                currentlySubscribed = isSubscribed,
                                            )
                                        }
                                    }
                                },
                                onChannelClick = {
                                    if (video.channelUrl.isNotBlank()) {
                                        onChannelClick(video.channelUrl)
                                    }
                                },
                            )
                        }

                        if (details != null && details.relatedVideos.isNotEmpty()) {
                            item {
                                Text(
                                    text = strings.relatedVideos,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }

                            items(details.relatedVideos, key = { it.url }) { related ->
                                CompactVideoRow(
                                    video = related,
                                    onClick = {
                                        playbackController.playVideo(related, details.relatedVideos)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Download Quality Dialog
    if (showDownloadDialog) {
        val details = (detailsState as? UiState.Success)?.data
        val downloadOptions = details?.qualities.orEmpty()
            .filter { (!it.isVideoOnly && !it.videoUrl.isNullOrBlank()) || (it.isAudioOnly && !it.audioUrl.isNullOrBlank()) }
        AlertDialog(
            onDismissRequest = { showDownloadDialog = false },
            title = { Text(strings.download) },
            text = {
                if (downloadOptions.isEmpty()) {
                    Text(strings.noInternetOrFailed)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        downloadOptions.forEach { option ->
                            val targetUrl = if (option.isAudioOnly) option.audioUrl else option.videoUrl
                            if (!targetUrl.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            DownloadWorker.enqueue(
                                                context = context,
                                                videoUrl = video.url,
                                                videoId = video.id,
                                                title = video.title,
                                                channelName = video.channelName,
                                                thumbnailUrl = video.thumbnailUrl,
                                                streamUrl = targetUrl,
                                                isAudioOnly = option.isAudioOnly,
                                                qualityLabel = option.label,
                                                fileExt = option.formatSuffix,
                                            )
                                            Toast.makeText(context, strings.downloadStarted, Toast.LENGTH_SHORT).show()
                                            showDownloadDialog = false
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (option.isAudioOnly) Icons.Default.Headphones else Icons.Default.Download,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = if (option.isAudioOnly) strings.downloadAudio else "${strings.downloadVideo} (${option.label})",
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDownloadDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerMetadataSection(
    video: VideoItem,
    details: VideoDetails?,
    isLiked: Boolean,
    isWatchLater: Boolean,
    isSubscribed: Boolean,
    descriptionExpanded: Boolean,
    onToggleDescription: () -> Unit,
    onLikeClick: () -> Unit,
    onWatchLaterClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onSubscribeClick: () -> Unit,
    onChannelClick: () -> Unit,
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = video.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        val meta = buildList {
            if (video.viewCount >= 0) add("${formatCompactCount(video.viewCount)} ${strings.views}")
            if (video.uploadDateText.isNotBlank()) add(video.uploadDateText)
        }
        if (meta.isNotEmpty()) {
            Text(
                text = meta.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Action Pills Row
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayerActionChip(
                icon = if (isLiked) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                label = if (isLiked) strings.liked else strings.like,
                active = isLiked,
                activeColor = ProTubeGold,
                onClick = onLikeClick,
                testTag = "player_like_button",
            )
            PlayerActionChip(
                icon = Icons.Default.WatchLater,
                label = if (isWatchLater) strings.saved else strings.watchLater,
                active = isWatchLater,
                activeColor = ProTubeGold,
                onClick = onWatchLaterClick,
                testTag = "player_watch_later_button",
            )
            PlayerActionChip(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                label = strings.addToPlaylist,
                active = false,
                activeColor = MaterialTheme.colorScheme.primary,
                onClick = onAddToPlaylistClick,
                testTag = "player_playlist_button",
            )
            PlayerActionChip(
                icon = Icons.Default.Download,
                label = strings.download,
                active = false,
                activeColor = MaterialTheme.colorScheme.primary,
                onClick = onDownloadClick,
                testTag = "player_download_button",
            )
            PlayerActionChip(
                icon = Icons.Default.Share,
                label = strings.share,
                active = false,
                activeColor = MaterialTheme.colorScheme.primary,
                onClick = onShareClick,
                testTag = "player_share_button",
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        // Channel Row
        if (video.channelName.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = video.channelUrl.isNotBlank(), onClick = onChannelClick),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    val avatar = details?.channelAvatarUrl ?: video.channelAvatarUrl
                    if (!avatar.isNullOrBlank()) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = video.channelName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    } else {
                        Icon(Icons.Default.Person, contentDescription = null)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.channelName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (details != null && details.subscriberCount >= 0) {
                        Text(
                            text = "${formatCompactCount(details.subscriberCount)} ${strings.subscribers}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (video.channelUrl.isNotBlank()) {
                    Button(
                        onClick = onSubscribeClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSubscribed) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (isSubscribed) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                Color.White
                            },
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("player_subscribe_button"),
                    ) {
                        Text(if (isSubscribed) strings.subscribed else strings.subscribe)
                    }
                }
            }
        }

        // Description Box
        if (details != null && details.description.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleDescription),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.description,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = if (descriptionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = details.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (descriptionExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        color = if (active) activeColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
