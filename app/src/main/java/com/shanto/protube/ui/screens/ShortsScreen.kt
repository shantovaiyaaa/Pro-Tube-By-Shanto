package com.shanto.protube.ui.screens

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.ui.components.EmptyStateView
import com.shanto.protube.ui.components.ErrorRetryView
import com.shanto.protube.ui.components.shareVideoUrl
import com.shanto.protube.ui.strings.LocalAppStrings
import com.shanto.protube.ui.theme.ProTubeGold
import com.shanto.protube.ui.theme.ProTubeRed
import com.shanto.protube.ui.viewmodel.ShortsViewModel
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(
    viewModel: ShortsViewModel,
    libraryRepository: LibraryRepository,
    onOpenFullPlayer: (VideoItem, List<VideoItem>) -> Unit,
    onChannelClick: (String) -> Unit,
    onWatchLaterClick: (VideoItem) -> Unit,
    onPauseMainPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val shortsState by viewModel.shortsState.collectAsStateWithLifecycle()
    val streamUrls by viewModel.streamUrls.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        onPauseMainPlayer()
    }

    val shortsExoPlayer = remember {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            shortsExoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when (val state = shortsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = ProTubeRed,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            is UiState.Error -> {
                ErrorRetryView(
                    message = state.message,
                    onRetry = { viewModel.loadShorts() },
                )
            }
            is UiState.Success -> {
                val shorts = state.data
                if (shorts.isEmpty()) {
                    EmptyStateView(
                        title = strings.noShortsAvailable,
                        icon = Icons.Default.VideoLibrary,
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { shorts.size })
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    var isMuted by remember { mutableStateOf(false) }
                    var isPaused by remember { mutableStateOf(false) }

                    LaunchedEffect(pagerState.currentPage, shorts.size) {
                        val activeVideo = shorts.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
                        isPaused = false
                        viewModel.resolvePlayableUrl(activeVideo)
                        shorts.getOrNull(pagerState.currentPage + 1)?.let {
                            viewModel.resolvePlayableUrl(it)
                        }
                        viewModel.loadMoreIfNeeded(pagerState.currentPage)
                    }

                    val activeVideo = shorts[pagerState.currentPage]
                    val activeStreamUrl = streamUrls[activeVideo.url]

                    LaunchedEffect(activeStreamUrl) {
                        if (!activeStreamUrl.isNullOrBlank()) {
                            shortsExoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(activeStreamUrl)))
                            shortsExoPlayer.prepare()
                            shortsExoPlayer.volume = if (isMuted) 0f else 1f
                            shortsExoPlayer.playWhenReady = !isPaused
                        } else {
                            shortsExoPlayer.stop()
                        }
                    }

                    LaunchedEffect(isMuted) {
                        shortsExoPlayer.volume = if (isMuted) 0f else 1f
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val video = shorts[page]
                        val isCurrent = page == pagerState.currentPage
                        val isLiked by libraryRepository.observeIsLiked(video.url)
                            .collectAsStateWithLifecycle(initialValue = false)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable {
                                    if (isCurrent) {
                                        isPaused = !isPaused
                                        if (isPaused) shortsExoPlayer.pause() else shortsExoPlayer.play()
                                    }
                                },
                        ) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (isCurrent && !activeStreamUrl.isNullOrBlank()) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            useController = false
                                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                            )
                                            player = shortsExoPlayer
                                        }
                                    },
                                    update = { view ->
                                        if (view.player != shortsExoPlayer) {
                                            view.player = shortsExoPlayer
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (isCurrent) {
                                CircularProgressIndicator(
                                    color = ProTubeRed,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }

                            if (isCurrent && isPaused) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp),
                                        )
                                    }
                                }
                            }

                            // Bottom gradient scrim
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                                        )
                                    ),
                            )

                            // Bottom video metadata & watch full button
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth(0.78f)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable(enabled = video.channelUrl.isNotBlank()) {
                                        onChannelClick(video.channelUrl)
                                    },
                                ) {
                                    Surface(
                                        color = ProTubeRed,
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = video.channelName.take(1).uppercase(),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = video.channelName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                Text(
                                    text = video.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                Button(
                                    onClick = { onOpenFullPlayer(video, shorts) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.18f),
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("shorts_watch_full_${video.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInFull,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.watchFullVideo)
                                }
                            }

                            // Right side action column
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 12.dp, bottom = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                IconButton(
                                    onClick = { isMuted = !isMuted },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Mute",
                                        tint = Color.White,
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                libraryRepository.toggleLiked(video, isLiked)
                                            }
                                        },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = strings.like,
                                            tint = if (isLiked) ProTubeGold else Color.White,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onWatchLaterClick(video) },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WatchLater,
                                        contentDescription = strings.watchLater,
                                        tint = Color.White,
                                    )
                                }

                                IconButton(
                                    onClick = { shareVideoUrl(context, video.title, video.url) },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = strings.share,
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
