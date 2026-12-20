package com.movieapp.presentation.screen.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movieapp.R
import com.movieapp.domain.model.CastMember
import com.movieapp.domain.model.MovieDetail
import com.movieapp.presentation.components.ErrorState
import com.movieapp.presentation.components.MovieImage
import com.movieapp.presentation.components.SkeletonBox
import com.movieapp.presentation.components.SkeletonText
import com.movieapp.presentation.components.hasRating
import com.movieapp.presentation.components.messageRes
import com.movieapp.presentation.components.movieStatusRes
import com.movieapp.presentation.components.runtimeText

private val BackdropHeight = 300.dp
private val PosterWidth = 112.dp
/** Quanto do pôster fica sobre o backdrop. */
private val PosterOverlap = 96.dp
private val TopBarHeight = 64.dp
private val ContentPadding = 20.dp

@Composable
fun MovieDetailScreen(
    onBackClick: () -> Unit,
    viewModel: MovieDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MovieDetailContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetryClick = viewModel::onRetryClick
    )
}

/** Versão sem ViewModel (stateless), para @Preview e testes de UI. */
@Composable
private fun MovieDetailContent(
    uiState: MovieDetailUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    val movie = uiState.movie
    val error = uiState.error // cópia local: smart cast não funciona em propriedade delegada (by)

    // A barra do topo fica sólida (e mostra o título) quando o pôster chega nela — e não
    // quando o backdrop some: em filmes com pouco conteúdo a página nem rola tanto, e o
    // pôster passaria por baixo do botão voltar.
    // derivedStateOf: só recompõe ao cruzar o limite, não a cada pixel rolado.
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val thresholdPx = with(density) { (BackdropHeight - PosterOverlap - TopBarHeight).toPx() } - statusBarPx
    val collapsed by remember(thresholdPx) {
        derivedStateOf { scrollState.value > thresholdPx.coerceAtLeast(0f) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            uiState.isLoading -> DetailSkeleton()

            error != null -> ErrorState(
                message = stringResource(error.messageRes()),
                onRetryClick = onRetryClick
            )

            movie != null -> DetailBody(movie = movie, scrollState = scrollState)
        }

        DetailTopBar(
            title = movie?.title,
            collapsed = collapsed && movie != null,
            onBackClick = onBackClick
        )
    }
}

@Composable
private fun DetailTopBar(
    title: String?,
    collapsed: Boolean,
    onBackClick: () -> Unit
) {
    val progress by animateFloatAsState(if (collapsed) 1f else 0f, label = "topBar")
    val surface = MaterialTheme.colorScheme.surfaceContainer

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(surface.copy(alpha = progress)) }
            .statusBarsPadding()
            .height(TopBarHeight)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sobre a imagem: botão branco com fundo escuro translúcido (legível em qualquer backdrop).
        // Com a barra sólida: o fundo some e o ícone assume a cor do tema.
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f * (1f - progress)))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.detail_back),
                tint = lerp(Color.White, MaterialTheme.colorScheme.onSurface, progress)
            )
        }
        AnimatedVisibility(visible = collapsed && title != null, enter = fadeIn(), exit = fadeOut()) {
            Text(
                text = title.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun DetailBody(movie: MovieDetail, scrollState: ScrollState) {
    val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        DetailHeader(movie = movie, scrollState = scrollState)

        Column(
            modifier = Modifier.padding(start = ContentPadding, end = ContentPadding, top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            StatRow(movie)

            if (movie.genres.isNotEmpty()) GenreChips(genres = movie.genres)

            movie.tagline?.let { Tagline(it) }

            Section(title = stringResource(R.string.detail_synopsis)) {
                ExpandableText(
                    text = movie.overview.ifBlank { stringResource(R.string.detail_synopsis_empty) }
                )
            }
        }

        if (movie.cast.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            SectionTitle(
                text = stringResource(R.string.detail_cast),
                modifier = Modifier.padding(horizontal = ContentPadding)
            )
            Spacer(modifier = Modifier.height(14.dp))
            CastRow(cast = movie.cast)
        }

        if (movie.productionCompanies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            Section(
                title = stringResource(R.string.detail_production),
                modifier = Modifier.padding(horizontal = ContentPadding)
            ) {
                Text(
                    text = movie.productionCompanies.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp + navigationBarPadding))
    }
}

/** Backdrop com parallax + pôster sobreposto + título. */
@Composable
private fun DetailHeader(movie: MovieDetail, scrollState: ScrollState) {
    val background = MaterialTheme.colorScheme.background

    Box {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BackdropHeight)
                .clipToBounds()
        ) {
            MovieImage(
                url = movie.backdropUrl ?: movie.posterUrl,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    // Parallax: a imagem anda na metade da velocidade do scroll.
                    // Lido só na fase de desenho (graphicsLayer), sem recomposição.
                    .graphicsLayer { translationY = scrollState.value * 0.5f }
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            // topo escurecido: legibilidade da status bar e do botão voltar
                            0f to Color.Black.copy(alpha = 0.45f),
                            0.3f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to background
                        )
                    )
            )
        }

        Row(
            modifier = Modifier.padding(
                start = ContentPadding,
                end = ContentPadding,
                top = BackdropHeight - PosterOverlap
            ),
            verticalAlignment = Alignment.Bottom
        ) {
            MovieImage(
                url = movie.posterUrl,
                contentDescription = null,
                fallbackText = movie.title,
                modifier = Modifier
                    .width(PosterWidth)
                    .aspectRatio(2f / 3f)
                    .shadow(elevation = 16.dp, shape = MaterialTheme.shapes.large)
                    .clip(MaterialTheme.shapes.large)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                // "Lançado" é o caso comum e vira ruído; só mostramos status fora do normal
                val statusRes = movieStatusRes(movie.status)
                if (statusRes != null && statusRes != R.string.status_released) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(statusRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/** Três cartões de informação rápida: nota, duração e ano. */
@Composable
private fun StatRow(movie: MovieDetail) {
    val noValue = stringResource(R.string.detail_no_value)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatTile(label = stringResource(R.string.detail_rating)) {
            if (movie.voteAverage.hasRating()) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                StatValue(stringResource(R.string.rating_format, movie.voteAverage))
                Text(
                    text = stringResource(R.string.rating_out_of_ten),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            } else {
                StatValue(stringResource(R.string.detail_rating_none))
            }
        }
        StatTile(label = stringResource(R.string.detail_duration)) {
            StatValue(movie.runtimeMinutes?.let { runtimeText(it) } ?: noValue)
        }
        StatTile(label = stringResource(R.string.detail_release)) {
            StatValue(movie.releaseYear ?: noValue)
        }
    }
}

@Composable
private fun RowScope.StatTile(
    label: String,
    value: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom, content = value)
    }
}

@Composable
private fun StatValue(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreChips(genres: List<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        genres.forEach { genre ->
            Text(
                text = genre,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

/** Tagline como citação: barra dourada à esquerda, itálico. */
@Composable
private fun Tagline(text: String) {
    val accent = MaterialTheme.colorScheme.primary
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontStyle = FontStyle.Italic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .drawBehind {
                drawLine(
                    color = accent,
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 3.dp.toPx()
                )
            }
            .padding(start = 14.dp)
    )
}

@Composable
private fun Section(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier) {
        SectionTitle(text = title)
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.semantics { heading() }
    )
}

/** Sinopse recolhida em 4 linhas, com "Ler mais" só quando o texto realmente não cabe. */
@Composable
private fun ExpandableText(text: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by remember { mutableStateOf(false) }

    Column(modifier = Modifier.animateContentSize()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow }
        )
        if (overflows || expanded) {
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.detail_read_less else R.string.detail_read_more),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CastRow(cast: List<CastMember>) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = ContentPadding),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(cast, key = { it.id }) { member ->
            CastItem(member)
        }
    }
}

@Composable
private fun CastItem(member: CastMember) {
    Column(
        modifier = Modifier
            .width(84.dp)
            .semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sem foto: iniciais do ator em vez de um círculo vazio
        MovieImage(
            url = member.profileUrl,
            contentDescription = null,
            fallbackText = member.name.initials(),
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = member.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (member.character.isNotEmpty()) {
            Text(
                text = member.character,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun String.initials(): String =
    split(' ')
        .filter { it.isNotBlank() }
        .let { parts -> listOfNotNull(parts.firstOrNull(), parts.drop(1).lastOrNull()) }
        .joinToString("") { it.first().uppercase() }

/** Skeleton com o mesmo layout da tela, para o conteúdo não "pular" ao carregar. */
@Composable
private fun DetailSkeleton() {
    val loadingDescription = stringResource(R.string.loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = loadingDescription }
    ) {
        Box {
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BackdropHeight),
                shape = RectangleShape
            )
            Row(
                modifier = Modifier.padding(
                    start = ContentPadding,
                    end = ContentPadding,
                    top = BackdropHeight - PosterOverlap
                ),
                verticalAlignment = Alignment.Bottom
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .width(PosterWidth)
                        .aspectRatio(2f / 3f),
                    shape = MaterialTheme.shapes.large
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkeletonText(widthFraction = 0.85f, height = 22.dp)
                    SkeletonText(widthFraction = 0.5f, height = 22.dp)
                }
            }
        }
        Column(
            modifier = Modifier.padding(ContentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    SkeletonBox(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp),
                        shape = MaterialTheme.shapes.large
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonText(widthFraction = 0.3f, height = 18.dp)
            SkeletonText(widthFraction = 1f)
            SkeletonText(widthFraction = 0.95f)
            SkeletonText(widthFraction = 0.7f)
        }
    }
}
