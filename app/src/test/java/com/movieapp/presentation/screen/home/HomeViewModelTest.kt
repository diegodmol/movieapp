package com.movieapp.presentation.screen.home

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
import kotlinx.coroutines.test.advanceTimeBy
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

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeMovieRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeMovieRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carrega populares ao iniciar`() = runTest(dispatcher) {
        repository.moviesByCategory[MovieCategory.POPULAR] = listOf(movie(1))

        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf(1), state.movies.map { it.id })
        assertNull(state.error)
    }

    @Test
    fun `erro ao carregar categoria aparece no estado da lista`() = runTest(dispatcher) {
        repository.moviesError = DataError.NETWORK

        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        assertEquals(DataError.NETWORK, viewModel.uiState.value.error)
    }

    @Test
    fun `resposta atrasada de categoria antiga nao sobrescreve a atual`() = runTest(dispatcher) {
        val slowPopular = CompletableDeferred<DataResult<List<Movie>>>()
        repository.pendingByCategory[MovieCategory.POPULAR] = slowPopular
        repository.moviesByCategory[MovieCategory.TOP_RATED] = listOf(movie(2))

        val viewModel = HomeViewModel(repository)
        advanceUntilIdle() // POPULAR fica pendente
        viewModel.onCategorySelected(MovieCategory.TOP_RATED)
        advanceUntilIdle()
        slowPopular.complete(DataResult.Success(listOf(movie(1)))) // chega depois
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(MovieCategory.TOP_RATED, state.selectedCategory)
        assertEquals(listOf(2), state.movies.map { it.id })
    }

    @Test
    fun `busca respeita o debounce e envia o texto sanitizado`() = runTest(dispatcher) {
        repository.searchResults = listOf(movie(3))
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("  mat")
        viewModel.onSearchQueryChanged("  matrix\n ")
        advanceTimeBy(100)
        assertTrue(repository.searchedQueries.isEmpty()) // ainda dentro do debounce
        assertTrue(viewModel.uiState.value.isSearching)

        advanceUntilIdle()
        assertEquals(listOf("matrix"), repository.searchedQueries) // uma única chamada
        assertEquals(listOf(3), viewModel.uiState.value.searchResults.map { it.id })
    }

    @Test
    fun `erro na busca fica separado do erro da lista`() = runTest(dispatcher) {
        repository.moviesByCategory[MovieCategory.POPULAR] = listOf(movie(1))
        repository.searchError = DataError.SERVER
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("matrix")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(DataError.SERVER, state.searchError)
        assertNull(state.error)
        assertEquals(listOf(1), state.movies.map { it.id })
    }

    @Test
    fun `texto sem conteudo pesquisavel nao chama a API`() = runTest(dispatcher) {
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("   \u200B ")
        advanceUntilIdle()

        assertTrue(repository.searchedQueries.isEmpty())
        assertFalse(viewModel.uiState.value.isSearching)
    }

    @Test
    fun `campo de busca e limitado ao tamanho maximo`() = runTest(dispatcher) {
        val viewModel = HomeViewModel(repository)
        viewModel.onSearchQueryChanged("a".repeat(500))
        assertEquals(100, viewModel.uiState.value.searchQuery.length)
    }

    private fun movie(id: Int) = Movie(
        id = id,
        title = "Filme $id",
        posterUrl = null,
        releaseYear = "2024",
        voteAverage = 7.0
    )
}

private class FakeMovieRepository : MovieRepository {
    val moviesByCategory = mutableMapOf<MovieCategory, List<Movie>>()
    val pendingByCategory = mutableMapOf<MovieCategory, CompletableDeferred<DataResult<List<Movie>>>>()
    var moviesError: DataError? = null

    var searchResults: List<Movie> = emptyList()
    var searchError: DataError? = null
    val searchedQueries = mutableListOf<String>()

    override suspend fun getMovies(category: MovieCategory): DataResult<List<Movie>> {
        pendingByCategory[category]?.let { return it.await() }
        moviesError?.let { return DataResult.Error(it) }
        return DataResult.Success(moviesByCategory[category].orEmpty())
    }

    override suspend fun searchMovies(query: String): DataResult<List<Movie>> {
        searchedQueries += query
        searchError?.let { return DataResult.Error(it) }
        return DataResult.Success(searchResults)
    }

    override suspend fun getMovieDetail(movieId: Int): DataResult<MovieDetail> =
        DataResult.Error(DataError.UNKNOWN)
}
