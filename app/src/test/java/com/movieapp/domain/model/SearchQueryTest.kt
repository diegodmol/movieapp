package com.movieapp.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchQueryTest {

    @Test
    fun `remove espacos extras nas pontas e no meio`() {
        assertEquals("o poderoso chefao", sanitizeSearchQuery("  o   poderoso  chefao "))
    }

    @Test
    fun `caracteres de controle viram espaco`() {
        assertEquals("Matrix Reloaded", sanitizeSearchQuery("Matrix\nReloaded\t\u0000"))
    }

    @Test
    fun `caracteres invisiveis de formatacao sao removidos`() {
        assertEquals("", sanitizeSearchQuery("\u200B\u200B"))
        assertEquals("Up", sanitizeSearchQuery("U\u200Bp"))
    }

    @Test
    fun `texto so com espacos fica vazio`() {
        assertEquals("", sanitizeSearchQuery("    "))
    }

    @Test
    fun `texto longo e limitado ao tamanho maximo`() {
        assertEquals(MAX_SEARCH_QUERY_LENGTH, sanitizeSearchQuery("a".repeat(500)).length)
    }

    @Test
    fun `acentos e caracteres especiais legitimos sao mantidos`() {
        assertEquals("Amélie & Cia: 2", sanitizeSearchQuery("Amélie & Cia: 2"))
    }
}
