package com.movieapp.presentation.theme

import androidx.compose.ui.graphics.Color

/*
 * Paleta "sala de cinema": preto profundo, dourado de cortina, vermelho de veludo.
 *
 * As superfícies seguem a escala tonal do Material 3 (surfaceContainer*): cada nível é um
 * degrau mais claro, então a hierarquia vem da cor e não de sombras — o que funciona
 * melhor num tema escuro.
 */

// Escuro (tema principal)
val CinemaBlack = Color(0xFF0B0B0F)
val CinemaContainerLowest = Color(0xFF08080B)
val CinemaContainerLow = Color(0xFF111116)
val CinemaContainer = Color(0xFF16161D)
val CinemaContainerHigh = Color(0xFF1F1F28)
val CinemaContainerHighest = Color(0xFF2A2A35)

val CinemaGold = Color(0xFFE2BC4A)
val CinemaGoldContainer = Color(0xFF3A3115)
val CinemaOnGoldContainer = Color(0xFFF6DF95)
val CinemaRed = Color(0xFFC0412B)
val CinemaCream = Color(0xFFF2ECDF)
val CinemaGray = Color(0xFF8A8A94)
val CinemaGrayLight = Color(0xFFB9B9C3)
val CinemaOutlineVariant = Color(0xFF2E2E38)
val CinemaError = Color(0xFFFFB4AB)

// Claro (fallback quando o sistema está em modo claro)
val PaperWhite = Color(0xFFFFFBF5)
val PaperContainerLowest = Color(0xFFFFFFFF)
val PaperContainerLow = Color(0xFFFAF5EC)
val PaperContainer = Color(0xFFF4EEE3)
val PaperContainerHigh = Color(0xFFEEE7DA)
val PaperContainerHighest = Color(0xFFE8E0D1)
val GoldDeep = Color(0xFF7A5C00)
val GoldDeepContainer = Color(0xFFFFE08E)
val InkGray = Color(0xFF5B5A63)
val InkOutlineVariant = Color(0xFFD8D1C4)
val ErrorDeep = Color(0xFFBA1A1A)
