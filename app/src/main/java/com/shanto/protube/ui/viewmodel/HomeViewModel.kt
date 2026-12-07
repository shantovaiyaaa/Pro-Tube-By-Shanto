package com.shanto.protube.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shanto.protube.data.model.HomeCategory
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.remote.YouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

class HomeViewModel(
    private val youTubeRepository: YouTubeRepository,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(HomeCategory.ALL)
    val selectedCategory: StateFlow<HomeCategory> = _selectedCategory.asStateFlow()

    private val _feedState = MutableStateFlow<UiState<List<VideoItem>>>(UiState.Loading)
    val feedState: StateFlow<UiState<List<VideoItem>>> = _feedState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private var nextPage: Page? = null
    private var hasMore = true

    init {
        loadCategory(HomeCategory.ALL)
    }

    fun selectCategory(category: HomeCategory) {
        if (_selectedCategory.value == category && _feedState.value is UiState.Success) return
        _selectedCategory.value = category
        loadCategory(category)
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            nextPage = null
            hasMore = true
            val result = youTubeRepository.getHomeFeed(_selectedCategory.value, null)
            result.fold(
                onSuccess = { paged ->
                    nextPage = paged.nextPage
                    hasMore = paged.nextPage != null
                    _feedState.value = UiState.Success(paged.items)
                },
                onFailure = { err ->
                    if (_feedState.value !is UiState.Success) {
                        _feedState.value = UiState.Error(err.localizedMessage ?: "Failed to load")
                    }
                }
            )
            _isRefreshing.value = false
        }
    }

    fun retry() {
        loadCategory(_selectedCategory.value)
    }

    private fun loadCategory(category: HomeCategory) {
        viewModelScope.launch {
            _feedState.value = UiState.Loading
            nextPage = null
            hasMore = true
            val result = youTubeRepository.getHomeFeed(category, null)
            result.fold(
                onSuccess = { paged ->
                    nextPage = paged.nextPage
                    hasMore = paged.nextPage != null
                    _feedState.value = UiState.Success(paged.items)
                },
                onFailure = { err ->
                    _feedState.value = UiState.Error(err.localizedMessage ?: "Failed to load feed")
                }
            )
        }
    }

    fun loadMore() {
        val currentNext = nextPage ?: return
        if (_isLoadingMore.value || !hasMore) return
        val currentItems = (_feedState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            _isLoadingMore.value = true
            val result = youTubeRepository.getHomeFeed(_selectedCategory.value, currentNext)
            result.fold(
                onSuccess = { paged ->
                    nextPage = paged.nextPage
                    hasMore = paged.nextPage != null
                    val merged = (currentItems + paged.items).distinctBy { it.url }
                    _feedState.value = UiState.Success(merged)
                },
                onFailure = {
                    // Keep existing items on pagination failure
                }
            )
            _isLoadingMore.value = false
        }
    }

    class Factory(private val repo: YouTubeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repo) as T
        }
    }
}
