package com.movieapp.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// App é "dark-first" por natureza (experiência de cinema), mas mantemos
// um fallback claro coerente caso o sistema esteja em modo claro.
private val DarkColors = darkColorScheme(
    primary = CinemaGold,
    onPrimary = CinemaBlack,
    primaryContainer = CinemaGoldContainer,
    onPrimaryContainer = CinemaOnGoldContainer,
    secondary = CinemaRed,
    onSecondary = CinemaCream,
    // Usado por botões tonais (ex.: "Tentar novamente"): sem isso, cai no roxo padrão do M3
    secondaryContainer = CinemaContainerHighest,
    onSecondaryContainer = CinemaCream,
    background = CinemaBlack,
    onBackground = CinemaCream,
    surface = CinemaBlack,
    onSurface = CinemaCream,
    surfaceVariant = CinemaContainerHigh,
    onSurfaceVariant = CinemaGrayLight,
    surfaceContainerLowest = CinemaContainerLowest,
    surfaceContainerLow = CinemaContainerLow,
    surfaceContainer = CinemaContainer,
    surfaceContainerHigh = CinemaContainerHigh,
    surfaceContainerHighest = CinemaContainerHighest,
    error = CinemaError,
    outline = CinemaGray,
    outlineVariant = CinemaOutlineVariant
)

private val LightColors = lightColorScheme(
    primary = GoldDeep,
    onPrimary = PaperContainerLowest,
    primaryContainer = GoldDeepContainer,
    onPrimaryContainer = CinemaBlack,
    secondary = CinemaRed,
    onSecondary = PaperContainerLowest,
    secondaryContainer = PaperContainerHighest,
    onSecondaryContainer = CinemaBlack,
    background = PaperWhite,
    onBackground = CinemaBlack,
    surface = PaperWhite,
    onSurface = CinemaBlack,
    surfaceVariant = PaperContainerHigh,
    onSurfaceVariant = InkGray,
    surfaceContainerLowest = PaperContainerLowest,
    surfaceContainerLow = PaperContainerLow,
    surfaceContainer = PaperContainer,
    surfaceContainerHigh = PaperContainerHigh,
    surfaceContainerHighest = PaperContainerHighest,
    error = ErrorDeep,
    outline = CinemaGray,
    outlineVariant = InkOutlineVariant
)

/** Cantos generosos e consistentes: pôsteres usam large, destaques usam extraLarge. */
private val MovieShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MovieAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Com targetSdk 35+ o app é sempre edge-to-edge: window.statusBarColor é ignorado.
    // A cor/contraste das barras do sistema já é tratada por enableEdgeToEdge() na MainActivity.
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MovieTypography,
        shapes = MovieShapes,
        content = content
    )
}
