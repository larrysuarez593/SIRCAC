package com.larrysuarez.sirca.caja.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja
import com.larrysuarez.sirca.comun.ui.componentes.formatoLempiras
import java.text.DateFormat
import java.util.Date

@Composable
internal fun MovimientoFila(movimiento: MovimientoCaja) {
    val tipo = when (movimiento.tipo) {
        MovimientoCaja.TIPO_PAGO_CUOTA -> "Pago de cuota"
        MovimientoCaja.TIPO_DESEMBOLSO -> "Desembolso"
        MovimientoCaja.TIPO_AHORRO -> "Depósito de ahorro"
        MovimientoCaja.TIPO_APORTACION_ORDINARIA -> "Aportación ordinaria"
        else -> movimiento.tipo
    }
    val fecha = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        .format(Date(movimiento.fechaMillis))
    val salida = movimiento.monto.esNegativo()
    val color = if (salida) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val fondo = if (salida) MaterialTheme.colorScheme.errorContainer
    else MaterialTheme.colorScheme.primaryContainer
    val importe = movimiento.monto.toString().toBigDecimalOrNull()?.abs() ?: movimiento.monto

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(40.dp).background(fondo, CircleShape), contentAlignment = Alignment.Center) {
                Text(if (salida) "↑" else "↓", style = MaterialTheme.typography.titleMedium, color = color)
            }
            Column(Modifier.weight(1f)) {
                Text(tipo, style = MaterialTheme.typography.titleSmall)
                Text(
                    fecha, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                (if (salida) "− " else "+ ") + formatoLempiras(importe),
                style = MaterialTheme.typography.titleSmall, color = color
            )
        }
    }
}