package com.larrysuarez.sirca.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GlassBlueColorScheme = darkColorScheme(
    primary = AzulAcento,
    onPrimary = Color(0xFF062038),
    primaryContainer = Color(0x4038BDF8),
    onPrimaryContainer = TextoClaro,
    secondary = AzulSecundario,
    onSecondary = Color(0xFF062038),
    secondaryContainer = Color(0x3D38BDF8),
    onSecondaryContainer = TextoClaro,
    background = Color.Transparent,
    onBackground = TextoClaro,
    surface = Color(0x2E1A4373),
    onSurface = TextoClaro,
    surfaceVariant = Color(0x361E4D82),
    onSurfaceVariant = TextoSecundario,
    surfaceContainerLowest = Color(0x22102C4D),
    surfaceContainerLow = Color(0x29153861),
    surfaceContainer = Color(0x331B4575),
    surfaceContainerHigh = Color(0x3D21528A),
    surfaceContainerHighest = Color(0x4728609E),
    outline = CristalBorde,
    outlineVariant = Color(0x2EFFFFFF),
    error = ErrorClaro,
    onError = Color(0xFF450A0A)
)

@Composable
fun SIRCATheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GlassBlueColorScheme,
        typography = Typography,
        content = content
    )
}
