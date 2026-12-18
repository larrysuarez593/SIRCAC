package com.larrysuarez.sirca.ui.dashboard.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import java.text.DateFormat
import java.util.Date

@Composable
internal fun TarjetaArqueoCaja(
    arqueos: List<ArqueoCaja>,
    nombresOperadores: Map<String, String>,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    error: Boolean,
    onRealizar: (String, String) -> Unit
) {
    var efectivoContado by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var mostrarFormulario by remember { mutableStateOf(false) }

    BackHandler(enabled = mostrarFormulario) {
        mostrarFormulario = false
    }

    if (mostrarFormulario) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { mostrarFormulario = false }) {
                Text("← Volver a arqueo de caja")
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Registrar arqueo de caja", style = MaterialTheme.typography.titleMedium)
                    Text("Compara el efectivo contado con la liquidez digital actual.")
                    OutlinedTextField(
                        value = efectivoContado,
                        onValueChange = { efectivoContado = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Efectivo contado (L)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = observaciones,
                        onValueChange = { observaciones = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Observaciones (requeridas si hay diferencia)") }
                    )
                    Button(
                        onClick = {
                            onRealizar(efectivoContado, observaciones)
                            efectivoContado = ""
                            observaciones = ""
                        },
                        enabled = !procesando && efectivoContado.isNotBlank()
                    ) {
                        if (procesando) CircularProgressIndicator() else Text("Registrar arqueo")
                    }
                    if (mensaje != null) {
                        Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    } else {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Arqueo de caja", style = MaterialTheme.typography.titleMedium)
                Text("Compara el efectivo contado con la liquidez digital actual.")
                Button(onClick = { mostrarFormulario = true }) {
                    Text("Registrar arqueo")
                }
                if (mensaje != null && !error) {
                    Text(mensaje, color = MaterialTheme.colorScheme.primary)
                }
                Text("Arqueos recientes", style = MaterialTheme.typography.titleSmall)
                if (cargando) CircularProgressIndicator()
                else if (arqueos.isEmpty()) Text("Aún no hay arqueos registrados.")
                else arqueos.forEach { arqueo ->
                    val fecha = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(arqueo.fechaMillis))
                    Text("$fecha · ${nombresOperadores[arqueo.realizadoPor] ?: "Directivo"}")
                    Text("Esperado L ${arqueo.saldoEsperado} · contado L ${arqueo.efectivoContado} · diferencia L ${arqueo.diferencia}")
                    if (arqueo.observaciones.isNotBlank()) Text("Observación: ${arqueo.observaciones}")
                }
            }
        }
    }
}
