package com.larrysuarez.sirca.prestamos.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta

@Composable
internal fun TarjetaExpedienteAprobado(
    prestamo: Prestamo,
    nombreSocio: String,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onPasarAPapeleo: (String) -> Unit
) {
    var confirmarPaso by remember(prestamo.id) { mutableStateOf(false) }
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto aprobado: L ${prestamo.montoBase}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Text("Votos recibidos: ${prestamo.aprobaciones.size} de 2")
            Button(
                onClick = { confirmarPaso = true },
                enabled = !cargando
            ) {
                if (yaEstaCargando) CircularProgressIndicator()
                else Text("Pasar a papeleo")
            }
        }
    }
    if (confirmarPaso) {
        AlertDialog(
            onDismissRequest = { confirmarPaso = false },
            title = { Text("Confirmar expediente") },
            text = {
                Text("¿Confirmas que el expediente está listo para pasar a papeleo?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarPaso = false
                        onPasarAPapeleo(prestamo.id)
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarPaso = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
