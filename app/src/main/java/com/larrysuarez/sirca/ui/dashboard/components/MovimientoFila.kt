package com.larrysuarez.sirca.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.MovimientoCaja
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

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tipo, style = MaterialTheme.typography.bodyLarge)
                Text(fecha, style = MaterialTheme.typography.bodySmall)
            }
            Text("L ${movimiento.monto}", fontWeight = FontWeight.Medium)
        }
    }
}
