package com.movieapp.presentation.components

import androidx.annotation.StringRes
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
