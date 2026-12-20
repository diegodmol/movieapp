package com.movieapp.presentation.screen.detail

import androidx.lifecycle.SavedStateHandle
import com.movieapp.domain.model.DataError
import com.movieapp.domain.model.DataResult
import com.movieapp.domain.model.Movie
import com.movieapp.domain.model.MovieCategory
import com.movieapp.domain.model.MovieDetail
import com.movieapp.domain.repository.MovieRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Roda com Robolectric porque o ViewModel lê o argumento com SavedStateHandle.toRoute(),
 * que usa android.os.Bundle internamente (indisponível na JVM pura).
 */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class MovieDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeDetailRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeDetailRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(movieId: Int = MOVIE_ID) =
        MovieDetailViewModel(repository, SavedStateHandle(mapOf("movieId" to movieId)))

    @Test
    fun `comeca em loading antes da resposta chegar`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertTrue(state.isLoading)
        assertNull(state.movie)
        assertNull(state.error)
    }

    @Test
    fun `carrega o detalhe do id recebido pela rota`() = runTest(dispatcher) {
        val viewModel = createViewModel(movieId = 99)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf(99), repository.requestedIds)
        assertEquals(99, state.movie?.id)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `erro do repositorio aparece no estado`() = runTest(dispatcher) {
        repository.nextResults += DataResult.Error(DataError.NETWORK)

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(DataError.NETWORK, state.error)
        assertFalse(state.isLoading)
        assertNull(state.movie)
    }

    @Test
    fun `tentar novamente apos erro carrega o filme e limpa o erro`() = runTest(dispatcher) {
        repository.nextResults += DataResult.Error(DataError.SERVER)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onRetryClick()
        assertTrue(viewModel.uiState.value.isLoading) // loading volta imediatamente
        assertNull(viewModel.uiState.value.error)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(MOVIE_ID, state.movie?.id)
        assertNull(state.error)
        assertFalse(state.isLoading)
        assertEquals(listOf(MOVIE_ID, MOVIE_ID), repository.requestedIds)
    }

    @Test
    fun `retry cancela a carga anterior e so o ultimo resultado vale`() = runTest(dispatcher) {
        val slowFirst = CompletableDeferred<DataResult<MovieDetail>>()
        repository.pending += slowFirst

        val viewModel = createViewModel()
        advanceUntilIdle() // primeira carga fica pendente
        viewModel.onRetryClick()
        advanceUntilIdle() // segunda carga conclui com sucesso

        // A primeira resposta chega atrasada com erro: não pode sobrescrever o sucesso
        slowFirst.complete(DataResult.Error(DataError.NETWORK))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(MOVIE_ID, state.movie?.id)
        assertNull(state.error)
        assertFalse(state.isLoading)
    }

    private companion object {
        const val MOVIE_ID = 42
    }
}

/**
 * Fake que responde, em ordem, primeiro as cargas pendentes ([pending]), depois os
 * resultados enfileirados ([nextResults]) e, por fim, um sucesso com o id pedido.
 */
private class FakeDetailRepository : MovieRepository {
    val pending = ArrayDeque<CompletableDeferred<DataResult<MovieDetail>>>()
    val nextResults = ArrayDeque<DataResult<MovieDetail>>()
    val requestedIds = mutableListOf<Int>()

    override suspend fun getMovieDetail(movieId: Int): DataResult<MovieDetail> {
        requestedIds += movieId
        pending.removeFirstOrNull()?.let { return it.await() }
        return nextResults.removeFirstOrNull() ?: DataResult.Success(detail(movieId))
    }

    override suspend fun getMovies(category: MovieCategory): DataResult<List<Movie>> =
        throw UnsupportedOperationException()

    override suspend fun searchMovies(query: String): DataResult<List<Movie>> =
        throw UnsupportedOperationException()

    private fun detail(id: Int) = MovieDetail(
        id = id,
        title = "Filme $id",
        overview = "",
        posterUrl = null,
        backdropUrl = null,
        releaseYear = "2024",
        voteAverage = 7.0,
        runtimeMinutes = null,
        status = null,
        tagline = null,
        genres = emptyList(),
        productionCompanies = emptyList(),
        cast = emptyList()
    )
}
