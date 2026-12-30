package com.larrysuarez.sirca.aportes.ui.componentes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.aportes.modelo.Aporte
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.comun.ui.componentes.EstadoVacio
import com.larrysuarez.sirca.comun.ui.componentes.EtiquetaEstado
import com.larrysuarez.sirca.comun.ui.componentes.FilaDato
import com.larrysuarez.sirca.comun.ui.componentes.Tarjeta
import com.larrysuarez.sirca.comun.ui.componentes.TonoEstado
import com.larrysuarez.sirca.comun.ui.componentes.formatoLempiras
import java.text.DateFormat
import java.util.Date

@Composable
internal fun TarjetaAhorros(
    socios: List<Socio>,
    aportes: List<Aporte>,
    totalAportes: String?,
    cargando: Boolean,
    procesando: Boolean,
    mensaje: String?,
    esError: Boolean,
    onRegistrar: (String, String, String, String) -> Unit
) {
    var socioId by remember(socios) { mutableStateOf(socios.firstOrNull()?.id.orEmpty()) }
    var tipo by remember { mutableStateOf(Aporte.AHORRO) }
    var monto by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var elegirSocio by remember { mutableStateOf(false) }
    var mostrarFormulario by remember { mutableStateOf(false) }
    val socioSeleccionado = socios.firstOrNull { it.id == socioId }

    BackHandler(enabled = mostrarFormulario) {
        mostrarFormulario = false
    }

    if (mostrarFormulario) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { mostrarFormulario = false }) {
                Text("← Volver a ahorros y aportaciones")
            }
            Tarjeta(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Registrar ahorro o aportación", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = { elegirSocio = true }, enabled = !procesando) {
                        Text(socioSeleccionado?.let { "Socio: ${it.nombre}" } ?: "Seleccionar socio")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { tipo = Aporte.AHORRO }, enabled = !procesando) {
                            Text(if (tipo == Aporte.AHORRO) "✓ Ahorro" else "Ahorro")
                        }
                        OutlinedButton(onClick = { tipo = Aporte.APORTACION_ORDINARIA }, enabled = !procesando) {
                            Text(if (tipo == Aporte.APORTACION_ORDINARIA) "✓ Aportación" else "Aportación")
                        }
                    }
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { if (it.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) monto = it },
                        label = { Text("Monto en lempiras") },
                        singleLine = true,
                        enabled = !procesando,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = observaciones,
                        onValueChange = { observaciones = it.take(160) },
                        label = { Text("Observaciones (opcional)") },
                        enabled = !procesando,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val id = socioId
                            val valor = monto.toBigDecimalOrNull()
                            if (id.isNotBlank() && valor != null && valor > java.math.BigDecimal.ZERO) {
                                onRegistrar(id, valor.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(), tipo, observaciones)
                                monto = ""
                                observaciones = ""
                            }
                        },
                        enabled = !procesando && !cargando && socioSeleccionado != null
                                && monto.toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } == true
                    ) {
                        if (procesando) CircularProgressIndicator() else Text("Registrar depósito")
                    }
                    if (mensaje != null) {
                        Text(mensaje, color = if (esError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Tarjeta(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ahorros y aportaciones", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Total recibido", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatoLempiras(totalAportes ?: "0.00"),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Button(onClick = { mostrarFormulario = true }) {
                        Text("Registrar ahorro")
                    }
                    if (mensaje != null && !esError) {
                        Text(mensaje, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (cargando) CircularProgressIndicator()
            else if (aportes.isEmpty()) EstadoVacio("Todavía no hay depósitos ni aportaciones.")
            else aportes.forEach { aporte ->
                Tarjeta(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val nombre = socios.firstOrNull { it.id == aporte.socioId }?.nombre ?: "Socio"
                        val esAhorro = aporte.tipo == Aporte.AHORRO
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(nombre, style = MaterialTheme.typography.titleSmall)
                            EtiquetaEstado(
                                if (esAhorro) "Ahorro" else "Aportación",
                                if (esAhorro) TonoEstado.EXITO else TonoEstado.INFO
                            )
                        }
                        FilaDato("Monto", formatoLempiras(aporte.monto))
                        FilaDato(
                            "Fecha",
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                .format(Date(aporte.fechaMillis))
                        )
                        if (aporte.observaciones.isNotBlank()) Text(
                            aporte.observaciones, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (elegirSocio) {
        AlertDialog(
            onDismissRequest = { elegirSocio = false },
            title = { Text("Seleccionar socio") },
            text = {
                Column {
                    socios.filter { it.esActivo() }.forEach { socio ->
                        TextButton(onClick = { socioId = socio.id; elegirSocio = false }) {
                            Text("${socio.nombre} · ${com.larrysuarez.sirca.comun.util.formatearDni(socio.dni)}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { elegirSocio = false }) { Text("Cerrar") } }
        )
    }
}
