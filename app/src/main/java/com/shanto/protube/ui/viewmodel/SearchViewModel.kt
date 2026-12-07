package com.shanto.protube.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shanto.protube.data.local.LibraryRepository
import com.shanto.protube.data.local.SearchHistoryEntity
import com.shanto.protube.data.model.UiState
import com.shanto.protube.data.model.VideoItem
import com.shanto.protube.data.remote.YouTubeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

class SearchViewModel(
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _suggestions = MutableStateFlow<List<String>>(emptyList())
    val suggestions: StateFlow<List<String>> = _suggestions.asStateFlow()

    private val _hasSubmittedSearch = MutableStateFlow(false)
    val hasSubmittedSearch: StateFlow<Boolean> = _hasSubmittedSearch.asStateFlow()

    private val _searchState = MutableStateFlow<UiState<List<VideoItem>>>(UiState.Success(emptyList()))
    val searchState: StateFlow<UiState<List<VideoItem>>> = _searchState.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = libraryRepository.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var suggestionJob: Job? = null
    private var nextPage: Page? = null

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        if (newQuery.isBlank()) {
            _hasSubmittedSearch.value = false
            _suggestions.value = emptyList()
            return
        }
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            delay(280L)
            _suggestions.value = youTubeRepository.getSuggestions(newQuery)
        }
    }

    fun submitSearch(queryText: String = _query.value) {
        val trimmed = queryText.trim()
        if (trimmed.isEmpty()) return
        _query.value = trimmed
        _suggestions.value = emptyList()
        _hasSubmittedSearch.value = true
        nextPage = null

        viewModelScope.launch {
            libraryRepository.addSearchQuery(trimmed)
            _searchState.value = UiState.Loading
            val result = youTubeRepository.search(trimmed, null)
            result.fold(
                onSuccess = { paged ->
                    nextPage = paged.nextPage
                    _searchState.value = UiState.Success(paged.items)
                },
                onFailure = { err ->
                    _searchState.value = UiState.Error(err.localizedMessage ?: "Search failed")
                }
            )
        }
    }

    fun loadMore() {
        val page = nextPage ?: return
        if (_isLoadingMore.value) return
        val currentItems = (_searchState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            _isLoadingMore.value = true
            val result = youTubeRepository.search(_query.value, page)
            result.fold(
                onSuccess = { paged ->
                    nextPage = paged.nextPage
                    _searchState.value = UiState.Success((currentItems + paged.items).distinctBy { it.url })
                },
                onFailure = { }
            )
            _isLoadingMore.value = false
        }
    }

    fun resetToHistory() {
        _hasSubmittedSearch.value = false
        _suggestions.value = emptyList()
    }

    fun removeHistoryItem(q: String) {
        viewModelScope.launch { libraryRepository.removeSearchQuery(q) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearSearchHistory() }
    }

    class Factory(
        private val youTubeRepository: YouTubeRepository,
        private val libraryRepository: LibraryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(youTubeRepository, libraryRepository) as T
        }
    }
}
