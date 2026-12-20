package com.movieapp.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.movieapp.presentation.screen.detail.MovieDetailScreen
import com.movieapp.presentation.screen.home.HomeScreen
import kotlinx.serialization.Serializable

/*
 * Rotas type-safe (Navigation 2.8+): os argumentos são propriedades tipadas,
 * sem montar strings "movie_detail/{movieId}" à mão.
 */
@Serializable
data object HomeRoute

@Serializable
data class MovieDetailRoute(val movieId: Int)

@Composable
fun MovieNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = HomeRoute
    ) {
        composable<HomeRoute>(
            exitTransition = { fadeOut(animationSpec = tween(200)) },
            popEnterTransition = { fadeIn(animationSpec = tween(200)) }
        ) {
            HomeScreen(
                onMovieClick = { movieId -> navController.navigate(MovieDetailRoute(movieId)) }
            )
        }

        composable<MovieDetailRoute>(
            enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
        ) {
            MovieDetailScreen(onBackClick = { navController.popBackStack() })
        }
    }
}
