package com.shanto.protube.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shanto.protube.data.local.DownloadEntity
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.local.LikedVideoEntity
import com.shanto.protube.data.local.PlaylistEntity
import com.shanto.protube.data.local.PlaylistVideoEntity
import com.shanto.protube.data.local.WatchHistoryEntity
import com.shanto.protube.data.local.WatchLaterEntity
import com.shanto.protube.data.model.AppLanguage
import com.shanto.protube.data.model.AppThemeMode
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.prefs.UserPreferencesRepository
import com.shanto.protube.data.prefs.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    val history: StateFlow<List<WatchHistoryEntity>> = libraryRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchLater: StateFlow<List<WatchLaterEntity>> = libraryRepository.watchLater
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedVideos: StateFlow<List<LikedVideoEntity>> = libraryRepository.likedVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = libraryRepository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = libraryRepository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observePlaylistVideos(playlistId: Long): Flow<List<PlaylistVideoEntity>> =
        libraryRepository.observePlaylistVideos(playlistId)

    fun observePlaylistCount(playlistId: Long): Flow<Int> =
        libraryRepository.observePlaylistCount(playlistId)

    fun removeFromHistory(url: String) = viewModelScope.launch { libraryRepository.removeFromHistory(url) }
    fun clearHistory() = viewModelScope.launch { libraryRepository.clearHistory() }

    fun removeWatchLater(url: String) = viewModelScope.launch { libraryRepository.removeWatchLater(url) }
    fun clearWatchLater() = viewModelScope.launch { libraryRepository.clearWatchLater() }

    fun removeLiked(url: String) = viewModelScope.launch { libraryRepository.removeLiked(url) }
    fun clearLiked() = viewModelScope.launch { libraryRepository.clearLiked() }

    fun createPlaylist(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) libraryRepository.createPlaylist(name)
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch { libraryRepository.deletePlaylist(id) }

    fun addVideoToPlaylist(playlistId: Long, video: VideoItem) = viewModelScope.launch {
        libraryRepository.addVideoToPlaylist(playlistId, video)
    }

    fun createPlaylistAndAddVideo(name: String, video: VideoItem) = viewModelScope.launch {
        if (name.isNotBlank()) {
            val id = libraryRepository.createPlaylist(name)
            libraryRepository.addVideoToPlaylist(id, video)
        }
    }

    fun removeVideoFromPlaylist(playlistId: Long, videoUrl: String) = viewModelScope.launch {
        libraryRepository.removeVideoFromPlaylist(playlistId, videoUrl)
    }

    fun deleteDownload(download: DownloadEntity) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            runCatching {
                if (download.localFilePath.isNotBlank()) {
                    File(download.localFilePath).delete()
                }
            }
        }
        libraryRepository.deleteDownload(download.videoUrl)
    }

    class Factory(private val repo: LibraryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(repo) as T
        }
    }
}

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferencesRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        preferencesRepository.setLanguage(language)
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        preferencesRepository.setThemeMode(mode)
    }

    fun setDefaultQuality(quality: String) = viewModelScope.launch {
        preferencesRepository.setDefaultQuality(quality)
    }

    fun setBackgroundPlay(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBackgroundPlayEnabled(enabled)
    }

    fun setAutoplay(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setAutoplayEnabled(enabled)
    }

    fun clearWatchHistory() = viewModelScope.launch {
        libraryRepository.clearHistory()
    }

    fun clearSearchHistory() = viewModelScope.launch {
        libraryRepository.clearSearchHistory()
    }

    fun clearCache(context: Context, onDone: () -> Unit) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            runCatching { context.cacheDir.deleteRecursively() }
            runCatching { context.externalCacheDir?.deleteRecursively() }
        }
        onDone()
    }

    class Factory(
        private val preferencesRepository: UserPreferencesRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesRepository, libraryRepository) as T
        }
    }
}
