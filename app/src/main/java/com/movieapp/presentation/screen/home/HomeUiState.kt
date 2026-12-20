package com.movieapp.presentation.screen.home

import com.movieapp.domain.model.DataError
import com.movieapp.domain.model.Movie
import com.movieapp.domain.model.MovieCategory

/**
 * Estado imutável da tela Home — única fonte de verdade para a UI (UDF).
 * A lista por categoria e a busca têm estados de erro separados, para que
 * um erro na busca nunca apareça na lista de categorias (e vice-versa).
 */
data class HomeUiState(
    val selectedCategory: MovieCategory = MovieCategory.POPULAR,
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = true,
    val error: DataError? = null,
    val searchQuery: String = "",
    val searchResults: List<Movie> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: DataError? = null
) {
    val isSearchMode: Boolean get() = searchQuery.isNotBlank()
}
