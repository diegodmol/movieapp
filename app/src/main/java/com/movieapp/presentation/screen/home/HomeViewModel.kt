package com.movieapp.presentation.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movieapp.domain.model.DataResult
import com.movieapp.domain.model.MAX_SEARCH_QUERY_LENGTH
import com.movieapp.domain.model.MovieCategory
import com.movieapp.domain.model.sanitizeSearchQuery
import com.movieapp.domain.repository.MovieRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var moviesJob: Job? = null
    private var searchJob: Job? = null

    init {
        loadMovies(MovieCategory.POPULAR)
    }

    fun onCategorySelected(category: MovieCategory) {
        if (category == _uiState.value.selectedCategory) return
        loadMovies(category)
    }

    fun onRetryClick() {
        loadMovies(_uiState.value.selectedCategory)
    }

    fun onSearchQueryChanged(input: String) {
        // Limita o que fica no campo; a sanitização completa acontece antes da chamada à API
        val query = input.take(MAX_SEARCH_QUERY_LENGTH)
        _uiState.update { it.copy(searchQuery = query) }
        search(query, debounce = true)
    }

    fun onSearchRetryClick() {
        search(_uiState.value.searchQuery, debounce = false)
    }

    private fun search(rawQuery: String, debounce: Boolean) {
        searchJob?.cancel()

        val query = sanitizeSearchQuery(rawQuery)
        if (query.isEmpty()) {
            _uiState.update {
                it.copy(searchResults = emptyList(), isSearching = false, searchError = null)
            }
            return
        }

        // Mostra o loading já durante o debounce, em vez de "Sem resultados"
        _uiState.update { it.copy(isSearching = true, searchError = null) }
        searchJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS) // evita uma chamada à API por tecla
            when (val result = repository.searchMovies(query)) {
                is DataResult.Success -> _uiState.update {
                    it.copy(searchResults = result.data, isSearching = false)
                }
                is DataResult.Error -> _uiState.update {
                    it.copy(searchResults = emptyList(), isSearching = false, searchError = result.error)
                }
            }
        }
    }

    private fun loadMovies(category: MovieCategory) {
        // Cancela a carga anterior: sem isso, a resposta de uma categoria antiga
        // podia chegar por último e mostrar os filmes errados.
        moviesJob?.cancel()
        _uiState.update { it.copy(selectedCategory = category, isLoading = true, error = null) }
        moviesJob = viewModelScope.launch {
            when (val result = repository.getMovies(category)) {
                is DataResult.Success -> _uiState.update {
                    it.copy(movies = result.data, isLoading = false)
                }
                is DataResult.Error -> _uiState.update {
                    it.copy(movies = emptyList(), isLoading = false, error = result.error)
                }
            }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 400L
    }
}
