package com.shanto.protube.data.model

import org.schabi.newpipe.extractor.Page

enum class HomeCategory(val id: String) {
    ALL("all"),
    MUSIC("music"),
    GAMING("gaming"),
    NEWS("news"),
    SPORTS("sports"),
    MOVIES("movies"),
}

data class VideoItem(
    val id: String,
    val url: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val channelAvatarUrl: String? = null,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val isShort: Boolean = false,
    val isLive: Boolean = false,
)

data class PagedVideos(
    val items: List<VideoItem>,
    val nextPage: Page? = null,
)

data class StreamQualityOption(
    val id: String,
    val label: String,
    val height: Int,
    val videoUrl: String?,
    val audioUrl: String?,
    val isVideoOnly: Boolean,
    val isAudioOnly: Boolean,
    val formatSuffix: String,
)

data class VideoDetails(
    val video: VideoItem,
    val description: String,
    val likeCount: Long,
    val subscriberCount: Long,
    val channelAvatarUrl: String?,
    val qualities: List<StreamQualityOption>,
    val audioStreamUrl: String?,
    val relatedVideos: List<VideoItem>,
)

data class ChannelDetails(
    val name: String,
    val url: String,
    val avatarUrl: String?,
    val bannerUrl: String?,
    val subscriberCount: Long,
    val description: String,
    val videos: List<VideoItem>,
    val nextPage: Page? = null,
)

enum class AppLanguage(val code: String) {
    BENGALI("bn"),
    ENGLISH("en"),
}

enum class AppThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val retryable: Boolean = true) : UiState<Nothing>
}
