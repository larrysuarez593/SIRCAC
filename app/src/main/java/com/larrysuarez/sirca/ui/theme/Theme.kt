package com.larrysuarez.sirca.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SircaLightColorScheme = lightColorScheme(
    primary = VerdePrimario,
    onPrimary = Color.White,
    primaryContainer = VerdeContenedor,
    onPrimaryContainer = VerdeOscuro,
    secondary = VerdeAcento,
    onSecondary = Color.White,
    secondaryContainer = VerdeContenedor,
    onSecondaryContainer = VerdeOscuro,
    background = FondoClaro,
    onBackground = TextoPrincipal,
    surface = SuperficieBlanca,
    onSurface = TextoPrincipal,
    surfaceVariant = SuperficieVariante,
    onSurfaceVariant = TextoSecundario,
    surfaceContainerLowest = SuperficieBlanca,
    surfaceContainerLow = SuperficieVariante,
    surfaceContainer = SuperficieBlanca,
    surfaceContainerHigh = SuperficieVariante,
    surfaceContainerHighest = BordeSuave,
    outline = BordeSuave,
    outlineVariant = BordeSuave,
    error = ErrorRojo,
    onError = Color.White
)

@Composable
fun SIRCATheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SircaLightColorScheme,
        typography = Typography,
        content = content
    )
}
