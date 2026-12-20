package com.movieapp.domain.repository

import com.movieapp.domain.model.DataResult
import com.movieapp.domain.model.Movie
import com.movieapp.domain.model.MovieCategory
import com.movieapp.domain.model.MovieDetail

/**
 * Contrato da fonte de dados de filmes. Os ViewModels dependem desta interface,
 * não da implementação (inversão de dependência) — o que permite usar um fake nos testes.
 */
interface MovieRepository {

    suspend fun getMovies(category: MovieCategory): DataResult<List<Movie>>

    /** [query] já deve chegar validada e sanitizada (ver SearchQuery). */
    suspend fun searchMovies(query: String): DataResult<List<Movie>>

    suspend fun getMovieDetail(movieId: Int): DataResult<MovieDetail>
}
