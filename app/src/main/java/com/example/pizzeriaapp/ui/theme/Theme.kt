package com.example.pizzeriaapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(

    primary = Carmin,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE3E6),
    onPrimaryContainer = Borgona,

    secondary = ExitoClaro,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEFE3),
    onSecondaryContainer = Color(0xFF194D30),

    tertiary = AdvertenciaClaro,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8C7),
    onTertiaryContainer = Color(0xFF634009),

    background = FondoClaro,
    onBackground = TextoClaro,

    surface = SuperficieClara,
    onSurface = TextoClaro,

    surfaceVariant = SuperficieVarianteClara,
    onSurfaceVariant = TextoSecundarioClaro,

    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF0F2F6),
    surfaceContainerHighest = SuperficieVarianteClara,

    outline = Color(0xFF788291),
    outlineVariant = BordeClaro,

    inverseSurface = Color(0xFF202631),
    inverseOnSurface = Color(0xFFF8F9FC),
    inversePrimary = RosaAcento,

    error = ErrorClaro,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(

    primary = RosaAcento,
    onPrimary = Color(0xFF581F2B),
    primaryContainer = CarminOscuro,
    onPrimaryContainer = Color(0xFFFFD9DD),

    secondary = ExitoOscuro,
    onSecondary = Color(0xFF153C28),
    secondaryContainer = Color(0xFF283A33),
    onSecondaryContainer = Color(0xFFB4D9C2),

    tertiary = AdvertenciaOscuro,
    onTertiary = Color(0xFF503400),
    tertiaryContainer = Color(0xFF59421F),
    onTertiaryContainer = Color(0xFFFFDDB0),

    background = FondoOscuro,
    onBackground = TextoOscuro,

    surface = SuperficieOscura,
    onSurface = TextoOscuro,

    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = TextoSecundarioOscuro,

    surfaceContainerLowest = FondoOscuro,
    surfaceContainerLow = SuperficieOscura,
    surfaceContainer = SuperficieOscura,
    surfaceContainerHigh = Color(0xFF29323F),
    surfaceContainerHighest = SuperficieVarianteOscura,

    outline = Color(0xFF929DAC),
    outlineVariant = BordeOscuro,

    inverseSurface = TextoOscuro,
    inverseOnSurface = FondoOscuro,
    inversePrimary = Carmin,

    error = ErrorOscuro,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun PizzeriaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {

    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}