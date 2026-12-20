package com.movieapp.data.remote.dto

import com.google.gson.annotations.SerializedName

/*
 * DTOs = formato bruto da API da TMDB.
 *
 * Regras:
 * - Só os campos que o app usa (campos não usados são ruído e superfície extra de erro).
 * - Todos anuláveis e com valor padrão: o Gson ignora a null-safety do Kotlin, então um
 *   campo ausente ou null na resposta viraria um NPE "impossível" mais tarde.
 *   Com todos os parâmetros tendo default, o Kotlin gera um construtor sem argumentos
 *   e o Gson passa a respeitar esses defaults.
 * - Nenhuma regra de negócio aqui: validação e valores de fallback ficam no MovieMappers.
 */

data class MovieListResponseDto(
    @SerializedName("results") val results: List<MovieDto>? = null
)

data class MovieDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null
)

data class MovieDetailDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Double? = null,
    @SerializedName("runtime") val runtime: Int? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("tagline") val tagline: String? = null,
    @SerializedName("genres") val genres: List<NamedDto>? = null,
    @SerializedName("production_companies") val productionCompanies: List<NamedDto>? = null
)

/** Gêneros e produtoras têm o mesmo formato { id, name } — um único DTO basta (DRY). */
data class NamedDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null
)

data class CreditsResponseDto(
    @SerializedName("cast") val cast: List<CastDto>? = null
)

data class CastDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("character") val character: String? = null,
    @SerializedName("profile_path") val profilePath: String? = null,
    @SerializedName("order") val order: Int? = null
)
