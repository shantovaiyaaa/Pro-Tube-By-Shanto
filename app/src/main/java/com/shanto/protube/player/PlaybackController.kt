package com.shanto.protube.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.shanto.protube.data.local.DownloadEntity
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.model.StreamQualityOption
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoDetails
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.prefs.UserPreferencesRepository
import com.shanto.protube.data.remote.YouTubeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class PlaybackController(
    private val context: Context,
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _currentVideo = MutableStateFlow<VideoItem?>(null)
    val currentVideo: StateFlow<VideoItem?> = _currentVideo.asStateFlow()

    private val _videoDetailsState = MutableStateFlow<UiState<VideoDetails>?>(null)
    val videoDetailsState: StateFlow<UiState<VideoDetails>?> = _videoDetailsState.asStateFlow()

    private val _selectedQuality = MutableStateFlow<StreamQualityOption?>(null)
    val selectedQuality: StateFlow<StreamQualityOption?> = _selectedQuality.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isAudioOnly = MutableStateFlow(false)
    val isAudioOnly: StateFlow<Boolean> = _isAudioOnly.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _queue = MutableStateFlow<List<VideoItem>>(emptyList())
    val queue: StateFlow<List<VideoItem>> = _queue.asStateFlow()

    private val _historyStack = mutableListOf<VideoItem>()
    private var lastNonAudioQuality: StreamQualityOption? = null
    private var isOfflinePlayback = false
    private var activeOfflineDownload: DownloadEntity? = null

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var loadJob: Job? = null

    private var pendingPlayAction: ((ExoPlayer) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _isBuffering.value = playbackState == Player.STATE_BUFFERING
            val player = PlaybackBridge.player
            if (player != null && player.duration > 0) {
                _durationMs.value = player.duration
            }
            if (playbackState == Player.STATE_ENDED && !isOfflinePlayback) {
                scope.launch {
                    val settings = preferencesRepository.settings.first()
                    if (settings.autoplayEnabled) {
                        playNext()
                    }
                }
            }
        }
    }

    init {
        PlaybackBridge.onPlayerAttached = { player ->
            player.addListener(playerListener)
            pendingPlayAction?.let { action ->
                pendingPlayAction = null
                action(player)
            }
        }
        PlaybackBridge.onNextRequested = { playNext() }
        PlaybackBridge.onPreviousRequested = { playPrevious() }
        PlaybackBridge.onAudioToggleRequested = { toggleAudioOnly() }

        connectMediaController()
        startProgressTracker()
    }

    private fun connectMediaController() {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                mediaController = future.get()
                PlaybackBridge.player?.let { player ->
                    player.removeListener(playerListener)
                    player.addListener(playerListener)
                }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = PlaybackBridge.player
                if (player != null) {
                    _currentPositionMs.value = player.currentPosition.coerceAtLeast(0L)
                    if (player.duration > 0) {
                        _durationMs.value = player.duration
                    }
                    _isPlaying.value = player.isPlaying
                }
                delay(500L)
            }
        }
    }

    fun getExoPlayer(): ExoPlayer? = PlaybackBridge.player

    fun playVideo(video: VideoItem, customQueue: List<VideoItem>? = null) {
        isOfflinePlayback = false
        activeOfflineDownload = null
        val previous = _currentVideo.value
        if (previous != null && previous.url != video.url) {
            _historyStack.add(previous)
        }
        _currentVideo.value = video
        if (customQueue != null) {
            _queue.value = customQueue
        }
        loadVideoStream(video)
    }

    fun retryCurrentVideo() {
        val video = _currentVideo.value ?: return
        if (isOfflinePlayback) {
            activeOfflineDownload?.let { playOfflineDownload(it) }
        } else {
            loadVideoStream(video)
        }
    }

    fun playOfflineDownload(download: DownloadEntity) {
        loadJob?.cancel()
        val file = File(download.localFilePath)
        if (!file.exists()) {
            _videoDetailsState.value = UiState.Error("Offline file not found")
            return
        }
        isOfflinePlayback = true
        activeOfflineDownload = download
        val video = VideoItem(
            id = download.videoId,
            url = download.videoUrl,
            title = download.title,
            channelName = download.channelName,
            channelUrl = "",
            thumbnailUrl = download.thumbnailUrl,
            durationSeconds = 0L,
            viewCount = 0L,
            uploadDateText = "Offline",
        )
        _currentVideo.value = video
        _isAudioOnly.value = download.isAudioOnly
        val offlineQuality = StreamQualityOption(
            id = "offline",
            label = if (download.isAudioOnly) "Audio Only" else download.qualityLabel,
            height = 720,
            videoUrl = if (download.isAudioOnly) null else file.toUri().toString(),
            audioUrl = if (download.isAudioOnly) file.toUri().toString() else null,
            isVideoOnly = false,
            isAudioOnly = download.isAudioOnly,
            formatSuffix = file.extension,
        )
        _selectedQuality.value = offlineQuality
        _videoDetailsState.value = UiState.Success(
            VideoDetails(
                video = video,
                description = "Offline playback (${download.qualityLabel})",
                likeCount = -1L,
                subscriberCount = -1L,
                channelAvatarUrl = null,
                qualities = listOf(offlineQuality),
                audioStreamUrl = if (download.isAudioOnly) file.toUri().toString() else null,
                relatedVideos = emptyList(),
            )
        )
        startExoPlayerWithOption(video, offlineQuality, 0L)
    }

    private fun loadVideoStream(video: VideoItem) {
        loadJob?.cancel()
        loadJob = scope.launch {
            _videoDetailsState.value = UiState.Loading
            _isBuffering.value = true

            val result = youTubeRepository.getVideoDetails(video.url)
            result.fold(
                onSuccess = { details ->
                    _currentVideo.value = details.video
                    _videoDetailsState.value = UiState.Success(details)
                    if (_queue.value.isEmpty() || _queue.value.none { it.url == details.video.url }) {
                        _queue.value = listOf(details.video) + details.relatedVideos
                    }

                    libraryRepository.recordWatchHistory(details.video)

                    val settings = preferencesRepository.settings.first()
                    val preferredOption = chooseQuality(
                        qualities = details.qualities,
                        preferredLabel = settings.defaultQuality,
                        audioOnly = _isAudioOnly.value,
                    )

                    if (preferredOption != null) {
                        _selectedQuality.value = preferredOption
                        if (!preferredOption.isAudioOnly) {
                            lastNonAudioQuality = preferredOption
                        }
                        startExoPlayerWithOption(details.video, preferredOption, 0L)
                    } else {
                        _isBuffering.value = false
                        _videoDetailsState.value = UiState.Error("No playable stream found for this video")
                    }
                },
                onFailure = { err ->
                    _isBuffering.value = false
                    _videoDetailsState.value = UiState.Error(
                        err.localizedMessage ?: "Failed to load stream"
                    )
                }
            )
        }
    }

    private fun chooseQuality(
        qualities: List<StreamQualityOption>,
        preferredLabel: String,
        audioOnly: Boolean,
    ): StreamQualityOption? {
        if (qualities.isEmpty()) return null
        if (audioOnly) {
            return qualities.firstOrNull { it.isAudioOnly } ?: qualities.first()
        }
        return qualities.firstOrNull { it.label.equals(preferredLabel, ignoreCase = true) }
            ?: qualities.firstOrNull { it.label == "720p" }
            ?: qualities.firstOrNull { !it.isAudioOnly }
            ?: qualities.first()
    }

    fun selectQuality(option: StreamQualityOption) {
        val video = _currentVideo.value ?: return
        val position = PlaybackBridge.player?.currentPosition ?: 0L
        _selectedQuality.value = option
        _isAudioOnly.value = option.isAudioOnly
        if (!option.isAudioOnly) {
            lastNonAudioQuality = option
        }
        startExoPlayerWithOption(video, option, position)
    }

    fun toggleAudioOnly() {
        val details = (_videoDetailsState.value as? UiState.Success)?.data ?: return
        val nextAudioOnly = !_isAudioOnly.value
        val target = if (nextAudioOnly) {
            details.qualities.firstOrNull { it.isAudioOnly }
        } else {
            lastNonAudioQuality
                ?: details.qualities.firstOrNull { !it.isAudioOnly }
        }
        if (target != null) {
            selectQuality(target)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        PlaybackBridge.player?.playbackParameters = PlaybackParameters(speed)
    }

    fun togglePlayPause() {
        val player = PlaybackBridge.player ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(positionMs: Long) {
        val player = PlaybackBridge.player ?: return
        val clamped = positionMs.coerceIn(0L, player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE)
        player.seekTo(clamped)
        _currentPositionMs.value = clamped
    }

    fun seekBy(deltaMs: Long) {
        val player = PlaybackBridge.player ?: return
        seekTo(player.currentPosition + deltaMs)
    }

    fun playNext() {
        val current = _currentVideo.value ?: return
        val currentQueue = _queue.value
        val idx = currentQueue.indexOfFirst { it.url == current.url }
        val nextItem = when {
            idx >= 0 && idx + 1 < currentQueue.size -> currentQueue[idx + 1]
            else -> (_videoDetailsState.value as? UiState.Success)?.data?.relatedVideos?.firstOrNull()
        }
        if (nextItem != null) {
            playVideo(nextItem, currentQueue)
        }
    }

    fun playPrevious() {
        val player = PlaybackBridge.player
        if (player != null && player.currentPosition > 5_000L) {
            player.seekTo(0L)
            return
        }
        val prev = _historyStack.removeLastOrNull()
        if (prev != null) {
            _currentVideo.value = prev
            loadVideoStream(prev)
        } else {
            val current = _currentVideo.value ?: return
            val currentQueue = _queue.value
            val idx = currentQueue.indexOfFirst { it.url == current.url }
            if (idx > 0) {
                playVideo(currentQueue[idx - 1], currentQueue)
            }
        }
    }

    fun pauseIfBackgroundDisabled(inPictureInPicture: Boolean) {
        if (inPictureInPicture) return
        scope.launch {
            val settings = preferencesRepository.settings.first()
            if (!settings.backgroundPlayEnabled) {
                PlaybackBridge.player?.pause()
            }
        }
    }

    fun stopPlayback() {
        PlaybackBridge.player?.stop()
        PlaybackBridge.player?.clearMediaItems()
        _currentVideo.value = null
        _videoDetailsState.value = null
        _isPlaying.value = false
    }

    @OptIn(UnstableApi::class)
    private fun startExoPlayerWithOption(
        video: VideoItem,
        option: StreamQualityOption,
        seekPositionMs: Long,
    ) {
        val execute: (ExoPlayer) -> Unit = { player ->
            val metadata = MediaMetadata.Builder()
                .setTitle(video.title)
                .setArtist(video.channelName)
                .setArtworkUri(video.thumbnailUrl.takeIf { it.isNotBlank() }?.toUri())
                .build()

            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(USER_AGENT)
                .setConnectTimeoutMs(20_000)
                .setReadTimeoutMs(20_000)
                .setAllowCrossProtocolRedirects(true)

            val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

            if (option.isVideoOnly && !option.videoUrl.isNullOrBlank() && !option.audioUrl.isNullOrBlank()) {
                val videoItem = MediaItem.Builder()
                    .setUri(option.videoUrl)
                    .setMediaMetadata(metadata)
                    .build()
                val audioItem = MediaItem.Builder()
                    .setUri(option.audioUrl)
                    .build()
                val videoSource = mediaSourceFactory.createMediaSource(videoItem)
                val audioSource = mediaSourceFactory.createMediaSource(audioItem)
                val merged = MergingMediaSource(videoSource, audioSource)
                player.setMediaSource(merged)
            } else {
                val streamUrl = if (option.isAudioOnly) option.audioUrl else option.videoUrl
                if (!streamUrl.isNullOrBlank()) {
                    val mediaItem = MediaItem.Builder()
                        .setMediaId(video.id)
                        .setUri(Uri.parse(streamUrl))
                        .setMediaMetadata(metadata)
                        .build()
                    player.setMediaItem(mediaItem)
                }
            }

            player.playbackParameters = PlaybackParameters(_playbackSpeed.value)
            player.prepare()
            if (seekPositionMs > 0L) {
                player.seekTo(seekPositionMs)
            }
            player.playWhenReady = true
        }

        val player = PlaybackBridge.player
        if (player != null) {
            execute(player)
        } else {
            pendingPlayAction = execute
            connectMediaController()
        }
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
