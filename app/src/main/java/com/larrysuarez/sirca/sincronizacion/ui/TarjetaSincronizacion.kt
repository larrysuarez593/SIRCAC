package com.larrysuarez.sirca.sincronizacion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta

@Composable
internal fun TarjetaSincronizacion(
    estado: EstadoSincronizacion,
    onSincronizarAhora: () -> Unit
) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Sincronización en la nube",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            val descripcion = when (estado) {
                EstadoSincronizacion.Comprobando ->
                    "Comprobando vinculación del dispositivo..."
                EstadoSincronizacion.NoVinculado ->
                    "Este dispositivo aún no está vinculado. Los datos se guardan solo en este teléfono."
                is EstadoSincronizacion.Vinculado ->
                    "Dispositivo vinculado. Los cambios pendientes se envían cuando hay conexión, una vez que el dispositivo esté aprobado."
            }
            Text(
                descripcion,
                style = MaterialTheme.typography.bodyMedium
            )
            if (estado is EstadoSincronizacion.Vinculado && estado.sincronizacionSolicitada) {
                Text(
                    "Sincronización solicitada",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = onSincronizarAhora,
                enabled = estado is EstadoSincronizacion.Vinculado
            ) {
                Text("Sincronizar ahora")
            }
        }
    }
}
