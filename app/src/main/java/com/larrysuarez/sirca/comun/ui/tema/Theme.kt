package com.larrysuarez.sirca.comun.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SircaLightColorScheme = lightColorScheme(
    primary = VerdePrimario,
    onPrimary = Color.White,
    primaryContainer = VerdeContenedor,
    onPrimaryContainer = VerdeOscuro,
    secondary = VerdeAcento,
    onSecondary = VerdeOscuro,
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
    surfaceContainerHighest = SuperficieBlanca,
    outline = BordeSuave,
    outlineVariant = BordeSuave,
    error = ErrorRojo,
    onError = Color.White
)

private val SircaDarkColorScheme = darkColorScheme(
    primary = VerdePrimarioOscuro,
    onPrimary = Color(0xFF00201C),
    primaryContainer = VerdeOscuro,
    onPrimaryContainer = VerdeContenedor,
    secondary = VerdeAcento,
    onSecondary = VerdeOscuro,
    secondaryContainer = VerdeOscuro,
    onSecondaryContainer = VerdeContenedor,
    background = FondoOscuro,
    onBackground = TextoPrincipalOscuro,
    surface = SuperficieOscura,
    onSurface = TextoPrincipalOscuro,
    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = TextoSecundarioOscuro,
    surfaceContainerLowest = FondoOscuro,
    surfaceContainerLow = SuperficieOscura,
    surfaceContainer = SuperficieOscura,
    surfaceContainerHigh = SuperficieVarianteOscura,
    surfaceContainerHighest = SuperficieOscura,
    outline = BordeOscuro,
    outlineVariant = BordeOscuro,
    error = ErrorRojoOscuro,
    onError = Color(0xFF601410)
)

private val SircaShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SIRCATheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) SircaDarkColorScheme else SircaLightColorScheme,
        typography = Typography,
        shapes = SircaShapes,
        content = content
    )
}
