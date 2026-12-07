package com.shanto.protube.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC")
    fun observeAll(): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchHistoryEntity)

    @Query("UPDATE watch_history SET lastPositionMs = :positionMs WHERE videoUrl = :videoUrl")
    suspend fun updatePosition(videoUrl: String, positionMs: Long)

    @Query("DELETE FROM watch_history WHERE videoUrl = :videoUrl")
    suspend fun deleteByUrl(videoUrl: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}

@Dao
interface WatchLaterDao {
    @Query("SELECT * FROM watch_later ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WatchLaterEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watch_later WHERE videoUrl = :videoUrl)")
    fun observeIsSaved(videoUrl: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WatchLaterEntity)

    @Query("DELETE FROM watch_later WHERE videoUrl = :videoUrl")
    suspend fun deleteByUrl(videoUrl: String)

    @Query("DELETE FROM watch_later")
    suspend fun clearAll()
}

@Dao
interface LikedVideoDao {
    @Query("SELECT * FROM liked_videos ORDER BY likedAt DESC")
    fun observeAll(): Flow<List<LikedVideoEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_videos WHERE videoUrl = :videoUrl)")
    fun observeIsLiked(videoUrl: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LikedVideoEntity)

    @Query("DELETE FROM liked_videos WHERE videoUrl = :videoUrl")
    suspend fun deleteByUrl(videoUrl: String)

    @Query("DELETE FROM liked_videos")
    suspend fun clearAll()
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY subscribedAt DESC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM subscriptions WHERE channelUrl = :channelUrl)")
    fun observeIsSubscribed(channelUrl: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SubscriptionEntity)

    @Query("DELETE FROM subscriptions WHERE channelUrl = :channelUrl")
    suspend fun deleteByUrl(channelUrl: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 30")
    fun observeAll(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_videos WHERE playlistId = :playlistId ORDER BY addedAt DESC")
    fun observePlaylistVideos(playlistId: Long): Flow<List<PlaylistVideoEntity>>

    @Query("SELECT COUNT(*) FROM playlist_videos WHERE playlistId = :playlistId")
    fun observePlaylistCount(playlistId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_videos WHERE playlistId = :playlistId")
    suspend fun deleteVideosForPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addVideoToPlaylist(video: PlaylistVideoEntity)

    @Query("DELETE FROM playlist_videos WHERE playlistId = :playlistId AND videoUrl = :videoUrl")
    suspend fun removeVideoFromPlaylist(playlistId: Long, videoUrl: String)

    @Query("SELECT EXISTS(SELECT 1 FROM playlist_videos WHERE playlistId = :playlistId AND videoUrl = :videoUrl)")
    suspend fun isVideoInPlaylist(playlistId: Long, videoUrl: String): Boolean
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE videoUrl = :videoUrl LIMIT 1")
    suspend fun getByUrl(videoUrl: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, progress = :progress, fileSizeBytes = :fileSizeBytes, localFilePath = :localFilePath WHERE videoUrl = :videoUrl")
    suspend fun updateProgress(
        videoUrl: String,
        status: String,
        progress: Int,
        fileSizeBytes: Long,
        localFilePath: String,
    )

    @Query("DELETE FROM downloads WHERE videoUrl = :videoUrl")
    suspend fun deleteByUrl(videoUrl: String)
}
