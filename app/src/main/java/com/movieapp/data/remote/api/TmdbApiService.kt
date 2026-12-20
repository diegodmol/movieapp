package com.movieapp.data.remote.api

import com.movieapp.data.remote.dto.CreditsResponseDto
import com.movieapp.data.remote.dto.MovieDetailDto
import com.movieapp.data.remote.dto.MovieListResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API da TMDB. A api_key e o idioma são adicionados em todas as chamadas
 * pelo interceptor do NetworkModule, por isso não aparecem aqui.
 */
interface TmdbApiService {

    @GET("movie/popular")
    suspend fun getPopularMovies(): MovieListResponseDto

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(): MovieListResponseDto

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(): MovieListResponseDto

    @GET("movie/upcoming")
    suspend fun getUpcomingMovies(): MovieListResponseDto

    /** O Retrofit faz o URL-encoding de [query]; include_adult=false filtra conteúdo adulto. */
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("include_adult") includeAdult: Boolean = false
    ): MovieListResponseDto

    @GET("movie/{movie_id}")
    suspend fun getMovieDetail(@Path("movie_id") movieId: Int): MovieDetailDto

    @GET("movie/{movie_id}/credits")
    suspend fun getMovieCredits(@Path("movie_id") movieId: Int): CreditsResponseDto
}
