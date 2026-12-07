package com.shanto.protube.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shanto.protube.data.model.VideoItem

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val videoUrl: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val watchedAt: Long = System.currentTimeMillis(),
    val lastPositionMs: Long = 0L,
) {
    fun toVideoItem() = VideoItem(
        id = videoId,
        url = videoUrl,
        title = title,
        channelName = channelName,
        channelUrl = channelUrl,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds,
        viewCount = viewCount,
        uploadDateText = uploadDateText,
    )
}

@Entity(tableName = "watch_later")
data class WatchLaterEntity(
    @PrimaryKey val videoUrl: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toVideoItem() = VideoItem(
        id = videoId,
        url = videoUrl,
        title = title,
        channelName = channelName,
        channelUrl = channelUrl,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds,
        viewCount = viewCount,
        uploadDateText = uploadDateText,
    )
}

@Entity(tableName = "liked_videos")
data class LikedVideoEntity(
    @PrimaryKey val videoUrl: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val likedAt: Long = System.currentTimeMillis(),
) {
    fun toVideoItem() = VideoItem(
        id = videoId,
        url = videoUrl,
        title = title,
        channelName = channelName,
        channelUrl = channelUrl,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds,
        viewCount = viewCount,
        uploadDateText = uploadDateText,
    )
}

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val channelUrl: String,
    val channelName: String,
    val avatarUrl: String?,
    val subscriberCount: Long,
    val subscribedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_videos")
data class PlaylistVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val videoUrl: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toVideoItem() = VideoItem(
        id = videoId,
        url = videoUrl,
        title = title,
        channelName = channelName,
        channelUrl = channelUrl,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds,
        viewCount = viewCount,
        uploadDateText = uploadDateText,
    )
}

object DownloadStatus {
    const val PENDING = "PENDING"
    const val DOWNLOADING = "DOWNLOADING"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val videoUrl: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val localFilePath: String,
    val isAudioOnly: Boolean,
    val qualityLabel: String,
    val status: String = DownloadStatus.PENDING,
    val progress: Int = 0,
    val fileSizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
)
