package com.movieapp.data.repository

import com.movieapp.data.remote.api.TmdbApiService
import com.movieapp.data.remote.dto.CastDto
import com.movieapp.data.remote.dto.CreditsResponseDto
import com.movieapp.data.remote.dto.MovieDetailDto
import com.movieapp.data.remote.dto.MovieDto
import com.movieapp.data.remote.dto.MovieListResponseDto
import com.movieapp.domain.model.DataError
import com.movieapp.domain.model.DataResult
import com.movieapp.domain.model.MovieCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class MovieRepositoryImplTest {

    private val api = FakeTmdbApiService()
    private val repository = MovieRepositoryImpl(api)

    // ---- Listagem por categoria ----

    @Test
    fun `cada categoria chama o endpoint correspondente`() = runTest {
        val expected = mapOf(
            MovieCategory.POPULAR to "popular",
            MovieCategory.TOP_RATED to "top_rated",
            MovieCategory.NOW_PLAYING to "now_playing",
            MovieCategory.UPCOMING to "upcoming"
        )
        expected.forEach { (category, endpoint) ->
            api.calls.clear()
            repository.getMovies(category)
            assertEquals(listOf(endpoint), api.calls)
        }
    }

    @Test
    fun `lista e convertida para o dominio descartando itens invalidos`() = runTest {
        api.movieList = MovieListResponseDto(
            results = listOf(
                MovieDto(id = 1, title = "Matrix"),
                MovieDto(id = null, title = "Sem id")
            )
        )

        val result = repository.getMovies(MovieCategory.POPULAR)

        assertEquals(listOf(1), result.successData().map { it.id })
    }

    @Test
    fun `resposta sem results vira lista vazia`() = runTest {
        api.movieList = MovieListResponseDto(results = null)

        val result = repository.getMovies(MovieCategory.POPULAR)

        assertEquals(emptyList<Any>(), result.successData())
    }

    // ---- Mapeamento de erros ----

    @Test
    fun `IOException vira erro de rede`() = runTest {
        api.listError = IOException("sem conexão")
        assertEquals(DataResult.Error(DataError.NETWORK), repository.getMovies(MovieCategory.POPULAR))
    }

    @Test
    fun `HttpException vira erro de servidor`() = runTest {
        api.listError = httpException(500)
        assertEquals(DataResult.Error(DataError.SERVER), repository.getMovies(MovieCategory.POPULAR))
    }

    @Test
    fun `excecao inesperada vira erro desconhecido`() = runTest {
        api.listError = IllegalStateException("JSON malformado")
        assertEquals(DataResult.Error(DataError.UNKNOWN), repository.getMovies(MovieCategory.POPULAR))
    }

    @Test
    fun `CancellationException e relancada e nao vira erro`() = runTest {
        api.listError = CancellationException("cancelado")
        try {
            repository.getMovies(MovieCategory.POPULAR)
            fail("CancellationException deveria ter sido relançada")
        } catch (e: CancellationException) {
            // esperado: engolir o cancelamento quebraria o cancelamento das coroutines
        }
    }

    // ---- Busca ----

    @Test
    fun `busca repassa o texto para a API`() = runTest {
        api.movieList = MovieListResponseDto(results = listOf(MovieDto(id = 7, title = "Up")))

        val result = repository.searchMovies("up")

        assertEquals(listOf("search:up"), api.calls)
        assertEquals(listOf(7), result.successData().map { it.id })
    }

    @Test
    fun `erro na busca tambem e mapeado`() = runTest {
        api.listError = IOException()
        assertEquals(DataResult.Error(DataError.NETWORK), repository.searchMovies("up"))
    }

    // ---- Detalhes ----

    @Test
    fun `detalhe combina dados do filme e elenco`() = runTest {
        api.credits = CreditsResponseDto(cast = listOf(CastDto(id = 5, name = "Keanu Reeves", order = 0)))

        val detail = repository.getMovieDetail(42).successData()

        assertEquals(42, detail.id)
        assertEquals(listOf(5), detail.cast.map { it.id })
        assertEquals(listOf("detail:42", "credits:42"), api.calls)
    }

    @Test
    fun `falha no elenco nao derruba o detalhe`() = runTest {
        api.creditsError = IOException()

        val detail = repository.getMovieDetail(42).successData()

        assertEquals(42, detail.id)
        assertTrue(detail.cast.isEmpty())
    }

    @Test
    fun `CancellationException no elenco e relancada`() = runTest {
        api.creditsError = CancellationException("cancelado")
        try {
            repository.getMovieDetail(42)
            fail("CancellationException deveria ter sido relançada")
        } catch (e: CancellationException) {
            // esperado
        }
    }

    @Test
    fun `falha no detalhe vira erro mesmo com elenco disponivel`() = runTest {
        api.detailError = httpException(404)
        assertEquals(DataResult.Error(DataError.SERVER), repository.getMovieDetail(42))
    }

    @Test
    fun `detalhe sem titulo e tratado como resposta invalida`() = runTest {
        api.detail = { id -> MovieDetailDto(id = id, title = null) }
        assertEquals(DataResult.Error(DataError.UNKNOWN), repository.getMovieDetail(42))
    }

    // ---- Helpers ----

    private fun <T> DataResult<T>.successData(): T =
        (this as? DataResult.Success)?.data ?: throw AssertionError("Esperava Success, veio $this")

    private fun httpException(code: Int) =
        HttpException(Response.error<Any>(code, "".toResponseBody(null)))
}

/** Fake do Retrofit: registra as chamadas e permite simular respostas ou exceptions. */
private class FakeTmdbApiService : TmdbApiService {
    val calls = mutableListOf<String>()

    var movieList = MovieListResponseDto(results = emptyList())
    var listError: Throwable? = null

    var detail: (Int) -> MovieDetailDto = { id -> MovieDetailDto(id = id, title = "Filme $id") }
    var detailError: Throwable? = null

    var credits = CreditsResponseDto(cast = emptyList())
    var creditsError: Throwable? = null

    private fun list(name: String): MovieListResponseDto {
        calls += name
        listError?.let { throw it }
        return movieList
    }

    override suspend fun getPopularMovies() = list("popular")
    override suspend fun getTopRatedMovies() = list("top_rated")
    override suspend fun getNowPlayingMovies() = list("now_playing")
    override suspend fun getUpcomingMovies() = list("upcoming")
    override suspend fun searchMovies(query: String, includeAdult: Boolean) = list("search:$query")

    override suspend fun getMovieDetail(movieId: Int): MovieDetailDto {
        calls += "detail:$movieId"
        detailError?.let { throw it }
        return detail(movieId)
    }

    override suspend fun getMovieCredits(movieId: Int): CreditsResponseDto {
        calls += "credits:$movieId"
        creditsError?.let { throw it }
        return credits
    }
}
