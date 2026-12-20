package com.movieapp.domain.model

/**
 * Resultado de uma operação, sem expor exceptions para a camada de apresentação.
 * O erro é tipado (não é texto): quem decide a mensagem exibida é a UI, via strings.xml.
 */
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Error(val error: DataError) : DataResult<Nothing>
}

enum class DataError {
    /** Sem conexão, timeout ou falha de rede. */
    NETWORK,

    /** A API respondeu com erro HTTP. */
    SERVER,

    /** Resposta inválida ou erro não previsto. */
    UNKNOWN
}
