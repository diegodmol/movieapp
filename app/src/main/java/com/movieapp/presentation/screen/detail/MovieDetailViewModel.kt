package com.movieapp.presentation.screen.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.movieapp.domain.model.DataResult
import com.movieapp.domain.repository.MovieRepository
import com.movieapp.presentation.navigation.MovieDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val repository: MovieRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val movieId: Int = savedStateHandle.toRoute<MovieDetailRoute>().movieId

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadMovieDetail()
    }

    fun onRetryClick() {
        loadMovieDetail()
    }

    private fun loadMovieDetail() {
        loadJob?.cancel() // evita duas cargas simultâneas com toques repetidos em "Tentar novamente"
        _uiState.update { it.copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            when (val result = repository.getMovieDetail(movieId)) {
                is DataResult.Success -> _uiState.update {
                    it.copy(movie = result.data, isLoading = false)
                }
                is DataResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }
}
