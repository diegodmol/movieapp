package com.movieapp.domain.model

/**
 * Filme na listagem. Contém apenas o que as telas de lista exibem.
 * Independente de API/rede (DTO) ou de banco.
 */
data class Movie(
    val id: Int,
    val title: String,
    val posterUrl: String?,
    /** Imagem horizontal, usada no carrossel de destaques. */
    val backdropUrl: String?,
    val releaseYear: String?,
    val voteAverage: Double
)

/** Detalhes completos de um filme, como exibidos na tela de detalhes. */
data class MovieDetail(
    val id: Int,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseYear: String?,
    val voteAverage: Double,
    val runtimeMinutes: Int?,
    val status: String?,
    val tagline: String?,
    val genres: List<String>,
    val productionCompanies: List<String>,
    val cast: List<CastMember>
)

data class CastMember(
    val id: Int,
    val name: String,
    val character: String,
    val profileUrl: String?
)

/** Categorias de listagem disponíveis na Home. Os textos ficam na camada de UI (strings.xml). */
enum class MovieCategory {
    POPULAR,
    TOP_RATED,
    NOW_PLAYING,
    UPCOMING
}
