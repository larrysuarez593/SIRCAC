package com.larrysuarez.sirca.comun.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun estilo(peso: FontWeight, tam: Int, linea: Int) = TextStyle(
    fontFamily = FontFamily.Default, fontWeight = peso,
    fontSize = tam.sp, lineHeight = linea.sp
)

val Typography = Typography(
    headlineLarge = estilo(FontWeight.Bold, 34, 40),
    headlineMedium = estilo(FontWeight.SemiBold, 28, 34),
    headlineSmall = estilo(FontWeight.SemiBold, 22, 28),
    titleLarge = estilo(FontWeight.SemiBold, 20, 26),
    titleMedium = estilo(FontWeight.SemiBold, 16, 22),
    titleSmall = estilo(FontWeight.Medium, 14, 20),
    bodyLarge = estilo(FontWeight.Normal, 16, 24),
    bodyMedium = estilo(FontWeight.Normal, 14, 20),
    bodySmall = estilo(FontWeight.Normal, 12, 16),
    labelLarge = estilo(FontWeight.Medium, 14, 20),
    labelMedium = estilo(FontWeight.Medium, 12, 16)
)