package com.movieapp.data.repository

import com.movieapp.data.remote.dto.CastDto
import com.movieapp.data.remote.dto.CreditsResponseDto
import com.movieapp.data.remote.dto.MovieDetailDto
import com.movieapp.data.remote.dto.MovieDto
import com.movieapp.data.remote.dto.NamedDto
import com.movieapp.domain.model.CastMember
import com.movieapp.domain.model.Movie
import com.movieapp.domain.model.MovieDetail

/*
 * Mappers DTO -> domínio. Também são a barreira de integridade dos dados recebidos:
 * tudo o que vem da API é tratado como não confiável e normalizado aqui.
 */

/** URL base de imagens da TMDB. É pública e fixa, por isso não precisa vir do BuildConfig. */
internal const val TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"
private const val POSTER_SIZE = "w500"
private const val BACKDROP_SIZE = "w780"
private const val PROFILE_SIZE = "w185"
private const val MAX_CAST = 10
private const val MAX_VOTE = 10.0

/**
 * Monta a URL de uma imagem da TMDB. Só aceita caminhos no formato esperado ("/abc123.jpg"),
 * assim um valor inesperado da API nunca vira uma URL para outro host.
 */
internal fun imageUrl(path: String?, size: String): String? =
    path?.takeIf { IMAGE_PATH.matches(it) }?.let { "$TMDB_IMAGE_BASE_URL$size$it" }

private val IMAGE_PATH = Regex("^/[A-Za-z0-9_\\-]+\\.(jpg|jpeg|png|webp)$")

/** "2024-05-17" -> "2024". Retorna null se a data não começar com um ano válido. */
internal fun yearOf(date: String?): String? =
    date?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }

private fun String?.cleanOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private fun Double?.toVote(): Double = (this ?: 0.0).coerceIn(0.0, MAX_VOTE)

/** Retorna null quando o filme não tem id ou título: um item assim não pode ser exibido/aberto. */
fun MovieDto.toDomainOrNull(): Movie? {
    val validId = id?.takeIf { it > 0 } ?: return null
    val validTitle = title.cleanOrNull() ?: return null
    return Movie(
        id = validId,
        title = validTitle,
        posterUrl = imageUrl(posterPath, POSTER_SIZE),
        backdropUrl = imageUrl(backdropPath, BACKDROP_SIZE),
        releaseYear = yearOf(releaseDate),
        voteAverage = voteAverage.toVote()
    )
}

/**
 * Converte a lista, descartando itens inválidos e ids repetidos.
 * Ids repetidos derrubariam o app, porque as listas Lazy usam o id como key.
 */
fun List<MovieDto>?.toDomain(): List<Movie> =
    orEmpty().mapNotNull { it.toDomainOrNull() }.distinctBy { it.id }

private fun CastDto.toDomainOrNull(): CastMember? {
    val validId = id?.takeIf { it > 0 } ?: return null
    val validName = name.cleanOrNull() ?: return null
    return CastMember(
        id = validId,
        name = validName,
        character = character.cleanOrNull().orEmpty(),
        profileUrl = imageUrl(profilePath, PROFILE_SIZE)
    )
}

private fun List<NamedDto>?.names(): List<String> =
    orEmpty().mapNotNull { it.name.cleanOrNull() }.distinct()

/** Retorna null se a resposta não tiver id/título válidos (resposta corrompida). */
fun MovieDetailDto.toDomainOrNull(credits: CreditsResponseDto?): MovieDetail? {
    val validId = id?.takeIf { it > 0 } ?: return null
    val validTitle = title.cleanOrNull() ?: return null
    return MovieDetail(
        id = validId,
        title = validTitle,
        overview = overview.cleanOrNull().orEmpty(),
        posterUrl = imageUrl(posterPath, POSTER_SIZE),
        backdropUrl = imageUrl(backdropPath, BACKDROP_SIZE),
        releaseYear = yearOf(releaseDate),
        voteAverage = voteAverage.toVote(),
        runtimeMinutes = runtime?.takeIf { it > 0 },
        status = status.cleanOrNull(),
        tagline = tagline.cleanOrNull(),
        genres = genres.names(),
        productionCompanies = productionCompanies.names(),
        cast = credits?.cast.orEmpty()
            .sortedBy { it.order ?: Int.MAX_VALUE }
            .mapNotNull { it.toDomainOrNull() }
            // O mesmo ator pode aparecer duas vezes (dois papéis): a key da LazyRow é o id
            .distinctBy { it.id }
            .take(MAX_CAST)
    )
}
