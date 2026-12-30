package com.larrysuarez.sirca.comun.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Solo presentación: no se usa para cálculos financieros. */
fun formatoLempiras(valor: Any?): String {
    val numero = valor?.toString()?.toBigDecimalOrNull() ?: return "L ${valor ?: "—"}"
    return "L " + DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(numero)
}

@Composable
fun TarjetaHeroMonto(
    titulo: String,
    monto: Any?,
    cargando: Boolean,
    noDisponible: Boolean,
    modifier: Modifier = Modifier,
    oculto: Boolean = false,
    onAlternarOculto: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                if (onAlternarOculto != null && !cargando && !noDisponible) {
                    TextButton(onClick = onAlternarOculto) { Text(if (oculto) "Mostrar" else "Ocultar") }
                }
            }
            when {
                cargando -> CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                noDisponible -> Text("No disponible", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                oculto -> Text("L ••••••", style = MaterialTheme.typography.headlineMedium)
                else -> Text(formatoLempiras(monto), style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@Composable
fun TarjetaMetrica(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                titulo, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(valor, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun FilaMenu(titulo: String, descripcion: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(
                    descripcion, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}