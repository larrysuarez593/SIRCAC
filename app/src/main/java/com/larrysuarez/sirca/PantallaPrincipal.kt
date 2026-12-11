package com.larrysuarez.sirca

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
fun PantallaPrincipal(
    nombreSocio: String,
    nombreCaja: String,
    saldoCaja: String?,
    carteraActiva: String?,
    proximoVencimiento: Long?,
    cargandoProximoVencimiento: Boolean,
    errorProximoVencimiento: Boolean,
    movimientos: List<MovimientoCaja>,
    error: String?,
    modifier: Modifier = Modifier,
    onCerrarSesion: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Hola, $nombreSocio", style = MaterialTheme.typography.titleLarge)
                Text(nombreCaja, style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onCerrarSesion) {
                Text("Salir")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Liquidez de caja", style = MaterialTheme.typography.titleMedium)
                if (saldoCaja == null) {
                    if (error == null) CircularProgressIndicator()
                    else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        "L $saldoCaja",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Próximo vencimiento", style = MaterialTheme.typography.titleMedium)
                if (cargandoProximoVencimiento) {
                    CircularProgressIndicator()
                } else if (errorProximoVencimiento) {
                    Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                } else if (proximoVencimiento == null) {
                    Text("No hay cuotas pendientes.", style = MaterialTheme.typography.bodyLarge)
                } else {
                    val fecha = DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(Date(proximoVencimiento))
                    Text(
                        "Vence el $fecha",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Cartera activa", style = MaterialTheme.typography.titleMedium)
                if (carteraActiva == null) {
                    if (error == null) CircularProgressIndicator()
                    else Text("No disponible", style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(
                        "L $carteraActiva",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium)
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        if (movimientos.isEmpty()) {
            Text("Todavía no hay movimientos registrados.", style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(movimientos, key = { it.id }) { movimiento ->
                    MovimientoFila(movimiento)
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun MovimientoFila(movimiento: MovimientoCaja) {
    val tipo = when (movimiento.tipo) {
        MovimientoCaja.TIPO_PAGO_CUOTA -> "Pago de cuota"
        MovimientoCaja.TIPO_DESEMBOLSO -> "Desembolso"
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
