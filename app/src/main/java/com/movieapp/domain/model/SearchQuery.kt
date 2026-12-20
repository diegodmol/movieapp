package com.movieapp.domain.model

/** Tamanho máximo aceito para o texto de busca (no campo e na chamada à API). */
const val MAX_SEARCH_QUERY_LENGTH = 100

private val WHITESPACE = Regex("\\s+")

/**
 * Valida e sanitiza o texto digitado antes de enviá-lo para a API:
 * - remove caracteres de controle (\n, \t, \u0000…) e de formatação invisíveis
 *   (ex.: zero-width space), que deixam a busca "vazia" visualmente;
 * - junta espaços repetidos e remove espaços nas pontas;
 * - limita o tamanho.
 *
 * Retorna string vazia quando não sobra nada pesquisável. O URL-encoding é feito pelo Retrofit.
 */
fun sanitizeSearchQuery(raw: String): String =
    raw.filterNot { it.category == CharCategory.FORMAT }
        // Controle vira espaço para "Matrix\nReloaded" não virar "MatrixReloaded"
        .map { if (it.category == CharCategory.CONTROL) ' ' else it }
        .joinToString("")
        .replace(WHITESPACE, " ")
        .trim()
        .take(MAX_SEARCH_QUERY_LENGTH)
