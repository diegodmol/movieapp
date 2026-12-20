package com.movieapp.data.repository

import com.movieapp.data.remote.dto.CastDto
import com.movieapp.data.remote.dto.CreditsResponseDto
import com.movieapp.data.remote.dto.MovieDetailDto
import com.movieapp.data.remote.dto.MovieDto
import com.movieapp.data.remote.dto.NamedDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MovieMappersTest {

    @Test
    fun `filme valido e convertido com url do poster e ano`() {
        val movie = MovieDto(
            id = 1,
            title = "  Matrix  ",
            posterPath = "/abc123.jpg",
            backdropPath = "/wide456.jpg",
            releaseDate = "1999-03-31",
            voteAverage = 8.7
        ).toDomainOrNull()!!

        assertEquals("Matrix", movie.title)
        assertEquals("https://image.tmdb.org/t/p/w500/abc123.jpg", movie.posterUrl)
        assertEquals("https://image.tmdb.org/t/p/w780/wide456.jpg", movie.backdropUrl)
        assertEquals("1999", movie.releaseYear)
        assertEquals(8.7, movie.voteAverage, 0.0)
    }

    @Test
    fun `campos ausentes na resposta nao quebram e usam fallback`() {
        val movie = MovieDto(id = 1, title = "Matrix").toDomainOrNull()!!

        assertNull(movie.posterUrl)
        assertNull(movie.releaseYear)
        assertEquals(0.0, movie.voteAverage, 0.0)
    }

    @Test
    fun `filme sem id ou sem titulo e descartado`() {
        assertNull(MovieDto(id = null, title = "Matrix").toDomainOrNull())
        assertNull(MovieDto(id = 0, title = "Matrix").toDomainOrNull())
        assertNull(MovieDto(id = 1, title = "   ").toDomainOrNull())
    }

    @Test
    fun `lista remove itens invalidos e ids repetidos`() {
        val movies = listOf(
            MovieDto(id = 1, title = "A"),
            MovieDto(id = 1, title = "A de novo"),
            MovieDto(id = null, title = "Sem id"),
            MovieDto(id = 2, title = "B")
        ).toDomain()

        assertEquals(listOf(1, 2), movies.map { it.id })
    }

    @Test
    fun `lista nula vira lista vazia`() {
        assertEquals(emptyList<Any>(), (null as List<MovieDto>?).toDomain())
    }

    @Test
    fun `caminho de imagem fora do formato esperado e ignorado`() {
        assertNull(imageUrl("https://evil.example.com/x.jpg", "w500"))
        assertNull(imageUrl("/../../x.jpg", "w500"))
        assertNull(imageUrl("", "w500"))
        assertNull(imageUrl(null, "w500"))
    }

    @Test
    fun `nota fora do intervalo e limitada entre 0 e 10`() {
        assertEquals(10.0, MovieDto(id = 1, title = "A", voteAverage = 42.0).toDomainOrNull()!!.voteAverage, 0.0)
        assertEquals(0.0, MovieDto(id = 1, title = "A", voteAverage = -3.0).toDomainOrNull()!!.voteAverage, 0.0)
    }

    @Test
    fun `data sem ano valido nao gera ano`() {
        assertNull(yearOf("abc"))
        assertNull(yearOf("19"))
        assertEquals("2024", yearOf("2024-05-17"))
    }

    @Test
    fun `detalhe ordena elenco, remove ator repetido e limita a 10`() {
        val cast = (1..15).map { CastDto(id = it, name = "Ator $it", order = 15 - it) } +
            CastDto(id = 15, name = "Ator 15", character = "Segundo papel", order = 0)

        val detail = MovieDetailDto(
            id = 10,
            title = "Filme",
            runtime = 0,
            tagline = "  ",
            genres = listOf(NamedDto(name = "Ação"), NamedDto(name = null), NamedDto(name = "Ação"))
        ).toDomainOrNull(CreditsResponseDto(cast = cast))!!

        assertEquals(10, detail.cast.size)
        assertEquals(15, detail.cast.first().id)
        assertEquals(detail.cast.map { it.id }.distinct(), detail.cast.map { it.id })
        assertEquals(listOf("Ação"), detail.genres)
        assertNull(detail.runtimeMinutes) // 0 minutos = duração desconhecida
        assertNull(detail.tagline)
    }

    @Test
    fun `detalhe sem creditos tem elenco vazio`() {
        val detail = MovieDetailDto(id = 10, title = "Filme").toDomainOrNull(credits = null)!!
        assertEquals(emptyList<Any>(), detail.cast)
    }

    @Test
    fun `detalhe sem id ou titulo e invalido`() {
        assertNull(MovieDetailDto(id = 10, title = null).toDomainOrNull(null))
        assertNull(MovieDetailDto(id = null, title = "Filme").toDomainOrNull(null))
    }
}
