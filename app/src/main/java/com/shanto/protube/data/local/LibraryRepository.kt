package com.shanto.protube.data.local

import com.shanto.protube.data.model.VideoItem
import kotlinx.coroutines.flow.Flow

class LibraryRepository(private val db: ProTubeDatabase) {

    private val historyDao = db.watchHistoryDao()
    private val watchLaterDao = db.watchLaterDao()
    private val likedDao = db.likedVideoDao()
    private val subscriptionDao = db.subscriptionDao()
    private val searchHistoryDao = db.searchHistoryDao()
    private val playlistDao = db.playlistDao()
    private val downloadDao = db.downloadDao()

    val history: Flow<List<WatchHistoryEntity>> = historyDao.observeAll()
    val watchLater: Flow<List<WatchLaterEntity>> = watchLaterDao.observeAll()
    val likedVideos: Flow<List<LikedVideoEntity>> = likedDao.observeAll()
    val subscriptions: Flow<List<SubscriptionEntity>> = subscriptionDao.observeAll()
    val searchHistory: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeAll()
    val playlists: Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()

    fun observeIsLiked(videoUrl: String): Flow<Boolean> = likedDao.observeIsLiked(videoUrl)
    fun observeIsWatchLater(videoUrl: String): Flow<Boolean> = watchLaterDao.observeIsSaved(videoUrl)
    fun observeIsSubscribed(channelUrl: String): Flow<Boolean> =
        subscriptionDao.observeIsSubscribed(channelUrl)

    fun observePlaylistVideos(playlistId: Long): Flow<List<PlaylistVideoEntity>> =
        playlistDao.observePlaylistVideos(playlistId)

    fun observePlaylistCount(playlistId: Long): Flow<Int> =
        playlistDao.observePlaylistCount(playlistId)

    suspend fun recordWatchHistory(video: VideoItem, positionMs: Long = 0L) {
        historyDao.upsert(
            WatchHistoryEntity(
                videoUrl = video.url,
                videoId = video.id,
                title = video.title,
                channelName = video.channelName,
                channelUrl = video.channelUrl,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                viewCount = video.viewCount,
                uploadDateText = video.uploadDateText,
                watchedAt = System.currentTimeMillis(),
                lastPositionMs = positionMs,
            )
        )
    }

    suspend fun removeFromHistory(videoUrl: String) = historyDao.deleteByUrl(videoUrl)
    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun toggleWatchLater(video: VideoItem, currentlySaved: Boolean) {
        if (currentlySaved) {
            watchLaterDao.deleteByUrl(video.url)
        } else {
            watchLaterDao.insert(
                WatchLaterEntity(
                    videoUrl = video.url,
                    videoId = video.id,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    viewCount = video.viewCount,
                    uploadDateText = video.uploadDateText,
                )
            )
        }
    }

    suspend fun removeWatchLater(videoUrl: String) = watchLaterDao.deleteByUrl(videoUrl)
    suspend fun clearWatchLater() = watchLaterDao.clearAll()

    suspend fun toggleLiked(video: VideoItem, currentlyLiked: Boolean) {
        if (currentlyLiked) {
            likedDao.deleteByUrl(video.url)
        } else {
            likedDao.insert(
                LikedVideoEntity(
                    videoUrl = video.url,
                    videoId = video.id,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    viewCount = video.viewCount,
                    uploadDateText = video.uploadDateText,
                )
            )
        }
    }

    suspend fun removeLiked(videoUrl: String) = likedDao.deleteByUrl(videoUrl)
    suspend fun clearLiked() = likedDao.clearAll()

    suspend fun toggleSubscription(
        channelUrl: String,
        channelName: String,
        avatarUrl: String?,
        subscriberCount: Long,
        currentlySubscribed: Boolean,
    ) {
        if (currentlySubscribed) {
            subscriptionDao.deleteByUrl(channelUrl)
        } else {
            subscriptionDao.insert(
                SubscriptionEntity(
                    channelUrl = channelUrl,
                    channelName = channelName,
                    avatarUrl = avatarUrl,
                    subscriberCount = subscriberCount,
                )
            )
        }
    }

    suspend fun unsubscribe(channelUrl: String) = subscriptionDao.deleteByUrl(channelUrl)

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            searchHistoryDao.upsert(SearchHistoryEntity(query = trimmed))
        }
    }

    suspend fun removeSearchQuery(query: String) = searchHistoryDao.deleteQuery(query)
    suspend fun clearSearchHistory() = searchHistoryDao.clearAll()

    suspend fun createPlaylist(name: String): Long {
        return playlistDao.createPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deleteVideosForPlaylist(playlistId)
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addVideoToPlaylist(playlistId: Long, video: VideoItem) {
        if (!playlistDao.isVideoInPlaylist(playlistId, video.url)) {
            playlistDao.addVideoToPlaylist(
                PlaylistVideoEntity(
                    playlistId = playlistId,
                    videoUrl = video.url,
                    videoId = video.id,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    viewCount = video.viewCount,
                    uploadDateText = video.uploadDateText,
                )
            )
        }
    }

    suspend fun removeVideoFromPlaylist(playlistId: Long, videoUrl: String) =
        playlistDao.removeVideoFromPlaylist(playlistId, videoUrl)

    suspend fun upsertDownload(entity: DownloadEntity) = downloadDao.upsert(entity)
    suspend fun deleteDownload(videoUrl: String) = downloadDao.deleteByUrl(videoUrl)
}
