package com.shanto.protube.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.local.SubscriptionEntity
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.remote.YouTubeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SubscriptionsViewModel(
    private val libraryRepository: LibraryRepository,
    private val youTubeRepository: YouTubeRepository,
) : ViewModel() {

    val subscriptions: StateFlow<List<SubscriptionEntity>> = libraryRepository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _feedState = MutableStateFlow<UiState<List<VideoItem>>>(UiState.Success(emptyList()))
    val feedState: StateFlow<UiState<List<VideoItem>>> = _feedState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            subscriptions.collectLatest { subs ->
                if (subs.isEmpty()) {
                    _feedState.value = UiState.Success(emptyList())
                } else {
                    loadLatestVideos(subs, showLoading = true)
                }
            }
        }
    }

    fun refresh() {
        val subs = subscriptions.value
        if (subs.isEmpty()) return
        viewModelScope.launch {
            _isRefreshing.value = true
            loadLatestVideos(subs, showLoading = false)
            _isRefreshing.value = false
        }
    }

    fun unsubscribe(channelUrl: String) {
        viewModelScope.launch {
            libraryRepository.unsubscribe(channelUrl)
        }
    }

    private suspend fun loadLatestVideos(subs: List<SubscriptionEntity>, showLoading: Boolean) {
        if (showLoading) _feedState.value = UiState.Loading
        try {
            val allVideos = coroutineScope {
                subs.take(10).map { sub ->
                    async {
                        youTubeRepository.getChannelLatestVideos(sub.channelUrl)
                    }
                }.awaitAll().flatten()
            }
            _feedState.value = UiState.Success(allVideos.distinctBy { it.url })
        } catch (e: Exception) {
            _feedState.value = UiState.Error(e.localizedMessage ?: "Failed to load subscription feed")
        }
    }

    class Factory(
        private val libraryRepository: LibraryRepository,
        private val youTubeRepository: YouTubeRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SubscriptionsViewModel(libraryRepository, youTubeRepository) as T
        }
    }
}
