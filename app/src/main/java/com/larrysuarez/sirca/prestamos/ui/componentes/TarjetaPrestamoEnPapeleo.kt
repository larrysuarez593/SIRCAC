package com.larrysuarez.sirca.prestamos.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo
import com.larrysuarez.sirca.comun.ui.componentes.SelectorFechaDialog
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta
import java.text.DateFormat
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
    var primerVencimiento by remember(prestamo.id) {
        mutableLongStateOf(fechaUnMesDespues())
    }
    var confirmarDesembolso by remember(prestamo.id) { mutableStateOf(false) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    val fechaVisible = DateFormat.getDateInstance(DateFormat.MEDIUM)
        .format(Date(primerVencimiento))

    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto aprobado: L ${prestamo.montoBase}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Button(
                onClick = { mostrarSelectorFecha = true },
                enabled = !cargando
            ) {
                Text("Primer vencimiento: $fechaVisible")
            }
            if (mostrarSelectorFecha) SelectorFechaDialog(
                fechaInicialMillis = primerVencimiento,
                onSeleccionar = { seleccion ->
                    primerVencimiento = maxOf(seleccion, inicioDeManana())
                },
                onCerrar = { mostrarSelectorFecha = false }
            )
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
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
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
