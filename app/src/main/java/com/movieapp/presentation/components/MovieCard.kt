package com.movieapp.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movieapp.R
import com.movieapp.domain.model.Movie
import com.movieapp.presentation.theme.CinemaGold

private const val POSTER_RATIO = 2f / 3f

/**
 * Card de filme da grade: pôster com selo de nota, título e ano.
 * Ao pressionar, o card "afunda" levemente — feedback tátil além do ripple.
 */
@Composable
fun MovieCard(
    movie: Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "cardScale")

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MaterialTheme.shapes.large)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClickLabel = stringResource(R.string.a11y_open_details),
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(POSTER_RATIO)
                .clip(MaterialTheme.shapes.large)
        ) {
            MovieImage(
                url = movie.posterUrl,
                contentDescription = null, // o título já é lido no texto abaixo
                fallbackText = movie.title,
                modifier = Modifier.matchParentSize()
            )
            if (movie.voteAverage.hasRating()) {
                RatingBadge(
                    rating = movie.voteAverage,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            }
        }

        Text(
            text = movie.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp)
        )

        movie.releaseYear?.let { year ->
            Text(
                text = year,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

/** Placeholder com o mesmo formato do [MovieCard], para o carregamento. */
@Composable
fun MovieCardSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(POSTER_RATIO),
            shape = MaterialTheme.shapes.large
        )
        SkeletonText(widthFraction = 0.85f, modifier = Modifier.padding(top = 4.dp))
        SkeletonText(widthFraction = 0.4f)
    }
}

/**
 * Selo de nota sobre imagens: fundo escuro translúcido funciona sobre qualquer pôster.
 * Para o TalkBack, lê "Nota 8,7 de 10" em vez de "estrela 8,7".
 */
@Composable
fun RatingBadge(
    rating: Double,
    modifier: Modifier = Modifier
) {
    val description = stringResource(R.string.a11y_rating, rating)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .clip(MaterialTheme.shapes.small)
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            // Dourado fixo: o selo é sempre escuro, então não segue o primary do tema claro
            tint = CinemaGold,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.size(3.dp))
        Text(
            text = stringResource(R.string.rating_format, rating),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
