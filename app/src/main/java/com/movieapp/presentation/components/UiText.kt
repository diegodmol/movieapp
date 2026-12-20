package com.movieapp.presentation.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.movieapp.R
import com.movieapp.domain.model.DataError
import com.movieapp.domain.model.MovieCategory

/** Textos de UI para tipos do domínio. O domínio não conhece strings nem recursos Android. */

@StringRes
fun DataError.messageRes(): Int = when (this) {
    DataError.NETWORK -> R.string.error_network
    DataError.SERVER -> R.string.error_server
    DataError.UNKNOWN -> R.string.error_unknown
}

@StringRes
fun MovieCategory.labelRes(): Int = when (this) {
    MovieCategory.POPULAR -> R.string.category_popular
    MovieCategory.TOP_RATED -> R.string.category_top_rated
    MovieCategory.NOW_PLAYING -> R.string.category_now_playing
    MovieCategory.UPCOMING -> R.string.category_upcoming
}

/**
 * A TMDB devolve o status sempre em inglês. Traduz os valores conhecidos; um valor
 * desconhecido retorna null e não é exibido (melhor omitir do que mostrar inglês na UI).
 */
@StringRes
fun movieStatusRes(status: String?): Int? = when (status) {
    "Released" -> R.string.status_released
    "Post Production" -> R.string.status_post_production
    "In Production" -> R.string.status_in_production
    "Planned" -> R.string.status_planned
    "Rumored" -> R.string.status_rumored
    "Canceled" -> R.string.status_canceled
    else -> null
}

/** "2h 15min", ou só "45min" quando não chega a uma hora (evita o "0h 45min"). */
@Composable
fun runtimeText(minutes: Int): String =
    if (minutes < 60) {
        stringResource(R.string.detail_runtime_minutes, minutes)
    } else {
        stringResource(R.string.detail_runtime, minutes / 60, minutes % 60)
    }

/** Nota 0 na TMDB significa "ainda sem votos" (comum em lançamentos), não nota zero. */
fun Double.hasRating(): Boolean = this > 0.0
