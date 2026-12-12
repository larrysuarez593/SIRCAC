package com.larrysuarez.sirca.ui.dashboard.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.Prestamo
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
internal fun TarjetaPrestamoEnPapeleo(
    prestamo: Prestamo,
    nombreSocio: String,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onDesembolsar: (String, Long) -> Unit,
    onGenerarPagare: (String) -> Unit
) {
    val context = LocalContext.current
    var primerVencimiento by remember(prestamo.id) {
        mutableStateOf<Long>(fechaUnMesDespues())
    }
    var confirmarDesembolso by remember(prestamo.id) { mutableStateOf(false) }
    val fechaVisible = DateFormat.getDateInstance(DateFormat.MEDIUM)
        .format(Date(primerVencimiento))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto aprobado: L ${prestamo.montoBase}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Button(
                onClick = {
                    val fecha = Calendar.getInstance().apply {
                        timeInMillis = primerVencimiento
                    }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            primerVencimiento = Calendar.getInstance().apply {
                                set(year, month, day, 12, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        },
                        fecha.get(Calendar.YEAR),
                        fecha.get(Calendar.MONTH),
                        fecha.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        datePicker.minDate = inicioDeManana()
                    }.show()
                },
                enabled = !cargando
            ) {
                Text("Primer vencimiento: $fechaVisible")
            }
            Button(
                onClick = { confirmarDesembolso = true },
                enabled = !cargando
            ) {
                if (yaEstaCargando) CircularProgressIndicator()
                else Text("Registrar desembolso")
            }
            OutlinedButton(
                onClick = { onGenerarPagare(prestamo.id) },
                enabled = !cargando
            ) {
                Text("Generar Pagaré PDF")
            }
        }
    }
    if (confirmarDesembolso) {
        AlertDialog(
            onDismissRequest = { confirmarDesembolso = false },
            title = { Text("Confirmar desembolso") },
            text = {
                Text("Se registrará un egreso de L ${prestamo.montoBase} para $nombreSocio. " +
                    "El primer vencimiento será $fechaVisible.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarDesembolso = false
                        onDesembolsar(prestamo.id, primerVencimiento)
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDesembolso = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
