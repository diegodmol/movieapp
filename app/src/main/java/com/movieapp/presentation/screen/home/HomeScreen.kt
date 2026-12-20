package com.movieapp.presentation.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movieapp.R
import com.movieapp.domain.model.Movie
import com.movieapp.domain.model.MovieCategory
import com.movieapp.presentation.components.EmptyState
import com.movieapp.presentation.components.ErrorState
import com.movieapp.presentation.components.MovieCard
import com.movieapp.presentation.components.MovieCardSkeleton
import com.movieapp.presentation.components.MovieImage
import com.movieapp.presentation.components.RatingBadge
import com.movieapp.presentation.components.SkeletonBox
import com.movieapp.presentation.components.SkeletonText
import com.movieapp.presentation.components.hasRating
import com.movieapp.presentation.components.labelRes
import com.movieapp.presentation.components.messageRes
import kotlin.math.absoluteValue
import androidx.compose.foundation.lazy.grid.items as gridItems

/** Quantos filmes vão para o carrossel de destaques (o resto segue na grade). */
private const val FEATURED_COUNT = 5

/** Só mostra destaques se ainda sobrar uma grade razoável depois deles. */
private const val MIN_MOVIES_FOR_FEATURED = FEATURED_COUNT + 4

private val GridMinCellSize = 150.dp
private val ScreenPadding = 16.dp

@Composable
fun HomeScreen(
    onMovieClick: (Int) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        uiState = uiState,
        onMovieClick = onMovieClick,
        onQueryChange = viewModel::onSearchQueryChanged,
        onCategorySelected = viewModel::onCategorySelected,
        onRetryClick = viewModel::onRetryClick,
        onSearchRetryClick = viewModel::onSearchRetryClick
    )
}

/** Versão sem ViewModel (stateless): recebe estado e callbacks, o que facilita @Preview e testes de UI. */
@Composable
private fun HomeContent(
    uiState: HomeUiState,
    onMovieClick: (Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (MovieCategory) -> Unit,
    onRetryClick: () -> Unit,
    onSearchRetryClick: () -> Unit
) {
    // Estados das grades ficam aqui em cima: ao entrar e sair da busca, a posição
    // de rolagem da lista principal é preservada.
    val mainGridState = rememberLazyGridState()
    val searchGridState = rememberLazyGridState()

    // Trocar de categoria volta ao topo. Guardado em rememberSaveable para que voltar
    // da tela de detalhes (que recompõe a Home) não seja confundido com uma troca.
    var lastCategory by rememberSaveable { mutableStateOf(uiState.selectedCategory) }
    LaunchedEffect(uiState.selectedCategory) {
        if (uiState.selectedCategory != lastCategory) {
            lastCategory = uiState.selectedCategory
            mainGridState.scrollToItem(0)
        }
    }

    // Cabeçalho ganha um tom de superfície quando há conteúdo rolando por baixo dele
    val activeGrid = if (uiState.isSearchMode) searchGridState else mainGridState
    val contentScrolled by remember(activeGrid) { derivedStateOf { activeGrid.canScrollBackward } }
    val headerColor by animateColorAsState(
        targetValue = if (contentScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.background
        },
        label = "headerColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .background(headerColor)
                .statusBarsPadding()
        ) {
            HomeHeader()
            SearchField(
                query = uiState.searchQuery,
                onQueryChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding, vertical = 8.dp)
            )
            AnimatedVisibility(
                visible = !uiState.isSearchMode,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CategoryChips(
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = onCategorySelected,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
            }
        }

        Crossfade(targetState = uiState.isSearchMode, label = "homeMode") { isSearchMode ->
            if (isSearchMode) {
                SearchResultsContent(
                    uiState = uiState,
                    gridState = searchGridState,
                    onMovieClick = onMovieClick,
                    onRetryClick = onSearchRetryClick
                )
            } else {
                MainContent(
                    uiState = uiState,
                    gridState = mainGridState,
                    onMovieClick = onMovieClick,
                    onRetryClick = onRetryClick
                )
            }
        }
    }
}

@Composable
private fun HomeHeader() {
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Campo de busca em formato de pílula, sem contorno: menos ruído visual que o OutlinedTextField. */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.search_placeholder)) },
        singleLine = true,
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        // A busca já acontece enquanto digita (debounce); o botão do teclado só o fecha
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            keyboard?.hide()
            focusManager.clearFocus()
        }),
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
private fun CategoryChips(
    selectedCategory: MovieCategory,
    onCategorySelected: (MovieCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(MovieCategory.entries) { category ->
            val selected = category == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(category) },
                label = { Text(stringResource(category.labelRes())) },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = Color.Transparent,
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
private fun MainContent(
    uiState: HomeUiState,
    gridState: LazyGridState,
    onMovieClick: (Int) -> Unit,
    onRetryClick: () -> Unit
) {
    when {
        uiState.isLoading -> HomeSkeleton(showFeatured = true)

        uiState.error != null -> ErrorState(
            message = stringResource(uiState.error.messageRes()),
            onRetryClick = onRetryClick
        )

        uiState.movies.isEmpty() -> EmptyState(
            title = stringResource(R.string.empty_movies_title),
            subtitle = stringResource(R.string.empty_movies_subtitle)
        )

        else -> {
            val movies = uiState.movies
            val featured = if (movies.size >= MIN_MOVIES_FOR_FEATURED) movies.take(FEATURED_COUNT) else emptyList()
            MovieGrid(
                movies = movies.drop(featured.size),
                gridState = gridState,
                onMovieClick = onMovieClick
            ) {
                if (featured.isNotEmpty()) {
                    fullWidthItem(key = "featured") {
                        FeaturedCarousel(
                            movies = featured,
                            onMovieClick = onMovieClick,
                            modifier = Modifier.bleedHorizontally(ScreenPadding)
                        )
                    }
                }
                fullWidthItem(key = "section") {
                    SectionHeader(title = stringResource(uiState.selectedCategory.labelRes()))
                }
            }
        }
    }
}

@Composable
private fun SearchResultsContent(
    uiState: HomeUiState,
    gridState: LazyGridState,
    onMovieClick: (Int) -> Unit,
    onRetryClick: () -> Unit
) {
    // Rolar os resultados fecha o teclado, liberando a tela para os pôsteres
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) keyboard?.hide()
    }
    // Resultados novos começam do topo
    LaunchedEffect(uiState.searchResults) {
        gridState.scrollToItem(0)
    }

    when {
        uiState.isSearching -> HomeSkeleton(showFeatured = false)

        uiState.searchError != null -> ErrorState(
            message = stringResource(uiState.searchError.messageRes()),
            onRetryClick = onRetryClick
        )

        uiState.searchResults.isEmpty() -> EmptyState(
            title = stringResource(R.string.empty_search_title),
            subtitle = stringResource(R.string.empty_search_subtitle)
        )

        else -> {
            val results = uiState.searchResults
            MovieGrid(movies = results, gridState = gridState, onMovieClick = onMovieClick) {
                fullWidthItem(key = "section") {
                    SectionHeader(
                        title = stringResource(R.string.search_results_for, uiState.searchQuery.trim()),
                        supporting = pluralStringResource(R.plurals.movies_count, results.size, results.size)
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieGrid(
    movies: List<Movie>,
    gridState: LazyGridState,
    onMovieClick: (Int) -> Unit,
    header: LazyGridScope.() -> Unit = {}
) {
    // A grade passa por baixo da barra de navegação (edge-to-edge), mas o último item não fica escondido
    val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = GridMinCellSize),
        state = gridState,
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 8.dp,
            bottom = 24.dp + navigationBarPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        header()
        gridItems(movies, key = { it.id }, contentType = { "movie" }) { movie ->
            MovieCard(
                movie = movie,
                onClick = { onMovieClick(movie.id) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun LazyGridScope.fullWidthItem(key: Any, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { heading() }
        )
        supporting?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

/**
 * Carrossel de destaques. Os cards vizinhos "espiam" nas bordas, sinalizando que dá
 * para deslizar. Sem rotação automática de propósito: carrosséis que andam sozinhos
 * atrapalham a leitura e a acessibilidade.
 */
@Composable
private fun FeaturedCarousel(
    movies: List<Movie>,
    onMovieClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { movies.size })

    Column(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.home_featured),
            modifier = Modifier.padding(horizontal = ScreenPadding)
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 36.dp),
            pageSpacing = 12.dp,
            key = { movies[it].id }
        ) { page ->
            val movie = movies[page]
            val pageDescription = stringResource(R.string.a11y_featured_page, page + 1, movies.size)
            FeaturedCard(
                movie = movie,
                onClick = { onMovieClick(movie.id) },
                modifier = Modifier
                    .semantics { stateDescription = pageDescription }
                    .graphicsLayer {
                        // O card central fica em tamanho cheio; os vizinhos, levemente menores
                        val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            .absoluteValue
                            .coerceIn(0f, 1f)
                        val scale = 1f - 0.06f * offset
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.35f * offset
                    }
            )
        }
        PagerIndicator(
            count = movies.size,
            current = pagerState.currentPage,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 14.dp, bottom = 8.dp)
        )
    }
}

@Composable
private fun FeaturedCard(
    movie: Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClickLabel = stringResource(R.string.a11y_open_details), onClick = onClick)
    ) {
        MovieImage(
            url = movie.backdropUrl ?: movie.posterUrl,
            contentDescription = null, // o título é lido no texto sobreposto
            modifier = Modifier.matchParentSize()
        )
        // Escurece só a metade de baixo: a imagem continua protagonista e o texto fica legível
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (movie.voteAverage.hasRating()) RatingBadge(rating = movie.voteAverage)
                movie.releaseYear?.let { year ->
                    Text(
                        text = year,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

/** Indicador de páginas: o item atual vira uma pílula alongada. Decorativo para o TalkBack. */
@Composable
private fun PagerIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(if (selected) 22.dp else 6.dp, label = "dotWidth")
            val color by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "dotColor"
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/** Skeleton com o mesmo layout da grade, para a troca loading → conteúdo não "pular". */
@Composable
private fun HomeSkeleton(showFeatured: Boolean) {
    val loadingDescription = stringResource(R.string.loading)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = GridMinCellSize),
        userScrollEnabled = false,
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = loadingDescription }
    ) {
        if (showFeatured) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SkeletonText(widthFraction = 0.35f, height = 18.dp)
                    SkeletonBox(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f),
                        shape = MaterialTheme.shapes.extraLarge
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SkeletonText(widthFraction = 0.3f, height = 18.dp, modifier = Modifier.padding(top = 8.dp))
        }
        items(6) { MovieCardSkeleton() }
    }
}

/**
 * Faz um item ocupar também o padding lateral da grade (de borda a borda da tela),
 * para o carrossel poder "vazar" nas laterais.
 */
private fun Modifier.bleedHorizontally(bleed: Dp): Modifier = layout { measurable, constraints ->
    val bleedPx = bleed.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minWidth + bleedPx * 2,
            maxWidth = constraints.maxWidth + bleedPx * 2
        )
    )
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(-bleedPx, 0)
    }
}
