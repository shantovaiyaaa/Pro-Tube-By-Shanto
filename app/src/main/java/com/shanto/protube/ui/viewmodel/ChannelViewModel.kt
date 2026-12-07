package com.shanto.protube.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.model.ChannelDetails
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.remote.YouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

class ChannelViewModel(
    private val channelUrl: String,
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _channelState = MutableStateFlow<UiState<ChannelDetails>>(UiState.Loading)
    val channelState: StateFlow<UiState<ChannelDetails>> = _channelState.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    val isSubscribed: StateFlow<Boolean> = libraryRepository.observeIsSubscribed(channelUrl)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var nextPage: Page? = null

    init {
        loadChannel()
    }

    fun loadChannel() {
        viewModelScope.launch {
            _channelState.value = UiState.Loading
            nextPage = null
            youTubeRepository.getChannelDetails(channelUrl, null).fold(
                onSuccess = { details ->
                    nextPage = details.nextPage
                    _channelState.value = UiState.Success(details)
                },
                onFailure = { err ->
                    _channelState.value = UiState.Error(err.localizedMessage ?: "Failed to load channel")
                }
            )
        }
    }

    fun loadMore() {
        val page = nextPage ?: return
        val current = (_channelState.value as? UiState.Success)?.data ?: return
        if (_isLoadingMore.value) return

        viewModelScope.launch {
            _isLoadingMore.value = true
            youTubeRepository.getChannelDetails(channelUrl, page).fold(
                onSuccess = { more ->
                    nextPage = more.nextPage
                    _channelState.value = UiState.Success(
                        current.copy(
                            videos = (current.videos + more.videos).distinctBy { it.url },
                            nextPage = more.nextPage,
                        )
                    )
                },
                onFailure = { }
            )
            _isLoadingMore.value = false
        }
    }

    fun toggleSubscription() {
        val details = (_channelState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            libraryRepository.toggleSubscription(
                channelUrl = channelUrl,
                channelName = details.name,
                avatarUrl = details.avatarUrl,
                subscriberCount = details.subscriberCount,
                currentlySubscribed = isSubscribed.value,
            )
        }
    }

    class Factory(
        private val channelUrl: String,
        private val youTubeRepository: YouTubeRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChannelViewModel(channelUrl, youTubeRepository, libraryRepository) as T
        }
    }
}
