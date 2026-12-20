package com.movieapp.data.repository

import com.movieapp.data.remote.api.TmdbApiService
import com.movieapp.domain.model.DataError
import com.movieapp.domain.model.DataResult
import com.movieapp.domain.model.Movie
import com.movieapp.domain.model.MovieCategory
import com.movieapp.domain.model.MovieDetail
import com.movieapp.domain.repository.MovieRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class MovieRepositoryImpl @Inject constructor(
    private val apiService: TmdbApiService
) : MovieRepository {

    override suspend fun getMovies(category: MovieCategory): DataResult<List<Movie>> =
        safeApiCall {
            val response = when (category) {
                MovieCategory.POPULAR -> apiService.getPopularMovies()
                MovieCategory.TOP_RATED -> apiService.getTopRatedMovies()
                MovieCategory.NOW_PLAYING -> apiService.getNowPlayingMovies()
                MovieCategory.UPCOMING -> apiService.getUpcomingMovies()
            }
            DataResult.Success(response.results.toDomain())
        }

    override suspend fun searchMovies(query: String): DataResult<List<Movie>> =
        safeApiCall {
            DataResult.Success(apiService.searchMovies(query).results.toDomain())
        }

    override suspend fun getMovieDetail(movieId: Int): DataResult<MovieDetail> =
        safeApiCall {
            val detail = apiService.getMovieDetail(movieId)
            // O elenco é opcional: se falhar, a tela de detalhes continua funcionando sem ele
            val credits = try {
                apiService.getMovieCredits(movieId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            detail.toDomainOrNull(credits)
                ?.let { DataResult.Success(it) }
                ?: DataResult.Error(DataError.UNKNOWN)
        }

    /**
     * Converte exceptions de rede/HTTP em um erro tipado.
     * CancellationException é sempre relançada: engoli-la quebraria o cancelamento
     * das coroutines (ex.: ViewModel destruído ou busca substituída por outra).
     */
    private suspend inline fun <T> safeApiCall(
        crossinline action: suspend () -> DataResult<T>
    ): DataResult<T> = try {
        action()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        DataResult.Error(DataError.NETWORK)
    } catch (e: HttpException) {
        DataResult.Error(DataError.SERVER)
    } catch (e: Exception) {
        DataResult.Error(DataError.UNKNOWN)
    }
}
