package com.shanto.protube.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.remote.YouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

class ShortsViewModel(
    private val youTubeRepository: YouTubeRepository,
) : ViewModel() {

    private val _shortsState = MutableStateFlow<UiState<List<VideoItem>>>(UiState.Loading)
    val shortsState: StateFlow<UiState<List<VideoItem>>> = _shortsState.asStateFlow()

    private val _streamUrls = MutableStateFlow<Map<String, String>>(emptyMap())
    val streamUrls: StateFlow<Map<String, String>> = _streamUrls.asStateFlow()

    private var nextPage: Page? = null
    private var isLoadingMore = false

    init {
        loadShorts()
    }

    fun loadShorts() {
        viewModelScope.launch {
            _shortsState.value = UiState.Loading
            nextPage = null
            val result = youTubeRepository.getShortsFeed(null)
            result.fold(
                onSuccess = { paged ->
                    nextPage = paged.nextPage
                    _shortsState.value = UiState.Success(paged.items)
                },
                onFailure = { err ->
                    _shortsState.value = UiState.Error(err.localizedMessage ?: "Failed to load Shorts")
                }
            )
        }
    }

    fun loadMoreIfNeeded(currentIndex: Int) {
        val currentList = (_shortsState.value as? UiState.Success)?.data ?: return
        if (currentIndex >= currentList.size - 3 && nextPage != null && !isLoadingMore) {
            viewModelScope.launch {
                isLoadingMore = true
                val result = youTubeRepository.getShortsFeed(nextPage)
                result.fold(
                    onSuccess = { paged ->
                        nextPage = paged.nextPage
                        _shortsState.value = UiState.Success((currentList + paged.items).distinctBy { it.url })
                    },
                    onFailure = { }
                )
                isLoadingMore = false
            }
        }
    }

    fun resolvePlayableUrl(video: VideoItem) {
        if (_streamUrls.value.containsKey(video.url)) return
        viewModelScope.launch {
            youTubeRepository.getVideoDetails(video.url).onSuccess { details ->
                val playable = details.qualities
                    .firstOrNull { !it.isAudioOnly && !it.isVideoOnly && !it.videoUrl.isNullOrBlank() }
                    ?.videoUrl
                    ?: details.qualities.firstOrNull { !it.videoUrl.isNullOrBlank() }?.videoUrl
                if (!playable.isNullOrBlank()) {
                    _streamUrls.value = _streamUrls.value + (video.url to playable)
                }
            }
        }
    }

    class Factory(private val repo: YouTubeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShortsViewModel(repo) as T
        }
    }
}
