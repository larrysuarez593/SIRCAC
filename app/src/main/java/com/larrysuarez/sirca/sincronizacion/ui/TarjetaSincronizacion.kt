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
    sincronizando: Boolean,
    mensaje: String?,
    onSincronizarAhora: () -> Unit
) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Sincronización en la nube", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Los cambios locales se sincronizan automáticamente cada 15 minutos cuando hay conexión.",
                style = MaterialTheme.typography.bodyMedium
            )
            if (mensaje != null) {
                Text(
                    mensaje,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = onSincronizarAhora,
                enabled = !sincronizando
            ) {
                Text(if (sincronizando) "Sincronizando..." else "Sincronizar ahora")
            }
        }
    }
}
