package com.larrysuarez.sirca.comun.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

enum class TonoEstado { NEUTRO, INFO, ADVERTENCIA, EXITO, ERROR }

@Composable
fun EtiquetaEstado(texto: String, tono: TonoEstado, modifier: Modifier = Modifier) {
    val oscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (fondo, letra) = when (tono) {
        TonoEstado.EXITO -> if (oscuro) Color(0xFF14532D) to Color(0xFFA7F3D0)
        else Color(0xFFD1FAE5) to Color(0xFF065F46)
        TonoEstado.INFO -> if (oscuro) Color(0xFF1E3A8A) to Color(0xFFBFDBFE)
        else Color(0xFFDBEAFE) to Color(0xFF1E40AF)
        TonoEstado.ADVERTENCIA -> if (oscuro) Color(0xFF78350F) to Color(0xFFFDE68A)
        else Color(0xFFFEF3C7) to Color(0xFF92400E)
        TonoEstado.ERROR -> if (oscuro) Color(0xFF7F1D1D) to Color(0xFFFECACA)
        else Color(0xFFFEE2E2) to Color(0xFF991B1B)
        TonoEstado.NEUTRO -> MaterialTheme.colorScheme.surfaceVariant to
                MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = texto,
        color = letra,
        style = MaterialTheme.typography.labelMedium,
        modifier = modifier
            .background(fondo, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}