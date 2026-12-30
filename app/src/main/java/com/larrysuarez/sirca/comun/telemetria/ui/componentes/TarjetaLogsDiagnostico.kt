package com.larrysuarez.sirca.comun.telemetria.ui.componentes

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
internal fun TarjetaLogsDiagnostico(onExportar: () -> Unit) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Diagnóstico de la aplicación", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Comparte los eventos locales recientes para ayudar a revisar fallos. No incluye PIN ni saldos.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onExportar) {
                Text("Compartir logs de diagnóstico")
            }
        }
    }
}
