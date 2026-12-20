package com.movieapp.presentation.screen.home

import androidx.lifecycle.SavedStateHandle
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

/**
 * Só o que o usuário escolheu/digitou vai para o [SavedStateHandle] (sobrevive à morte do
 * processo): a categoria e o texto da busca. Listas, loading e erros são recarregados da API
 * a partir deles — salvá-los ocuparia o Bundle (limite ~1 MB) com dados que podem estar velhos.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MovieRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            selectedCategory = restoreCategory(),
            searchQuery = savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var moviesJob: Job? = null
    private var searchJob: Job? = null

    init {
        val restored = _uiState.value
        loadMovies(restored.selectedCategory)
        // Processo recriado no meio de uma busca: refaz a busca na hora, sem debounce
        if (restored.isSearchMode) search(restored.searchQuery, debounce = false)
    }

    /** Guarda o nome (String) e não o enum: um valor renomeado/removido cai no padrão em vez de quebrar. */
    private fun restoreCategory(): MovieCategory =
        savedStateHandle.get<String>(KEY_CATEGORY)
            ?.let { saved -> MovieCategory.entries.find { it.name == saved } }
            ?: MovieCategory.POPULAR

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
        savedStateHandle[KEY_SEARCH_QUERY] = query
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
        savedStateHandle[KEY_CATEGORY] = category.name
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

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 400L
        internal const val KEY_CATEGORY = "home_selected_category"
        internal const val KEY_SEARCH_QUERY = "home_search_query"
    }
}
