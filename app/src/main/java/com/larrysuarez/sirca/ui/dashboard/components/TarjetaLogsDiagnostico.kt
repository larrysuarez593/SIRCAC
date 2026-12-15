package com.larrysuarez.sirca.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun TarjetaLogsDiagnostico(onExportar: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Diagnóstico de la aplicación", style = MaterialTheme.typography.titleMedium)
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
