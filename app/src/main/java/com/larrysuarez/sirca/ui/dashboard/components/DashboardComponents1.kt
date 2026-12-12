package com.larrysuarez.sirca.ui.dashboard

import com.larrysuarez.sirca.ui.dashboard.activities.PantallaActividades
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaGestionSocios
import com.larrysuarez.sirca.ui.dashboard.components.*
import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo
import com.larrysuarez.sirca.domain.model.RegistrarPagoPrestamoUseCase
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.core.util.Dinero
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

internal enum class DestinoPrincipal(val etiqueta: String, val simbolo: String) {
    INICIO("Inicio", "⌂"),
    CREDITOS("Créditos", "L"),
    AHORROS("Ahorros", "$"),
    ACTIVIDADES("Actividades", "✦"),
    CAJA("Caja", "¤"),
    GESTION("Gestión", "⚙")
}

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
    val socioSeleccionado = socios.firstOrNull { it.id == socioId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ahorros y aportaciones", style = MaterialTheme.typography.titleLarge)
                Text("Total recibido: L ${totalAportes ?: "0.00"}",
                    style = MaterialTheme.typography.titleMedium)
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

        Text("Movimientos recientes", style = MaterialTheme.typography.titleMedium)
        if (cargando) CircularProgressIndicator()
        else if (aportes.isEmpty()) Text("Todavía no hay depósitos ni aportaciones.")
        else aportes.forEach { aporte ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val nombre = socios.firstOrNull { it.id == aporte.socioId }?.nombre ?: "Socio"
                    Text(nombre, style = MaterialTheme.typography.titleSmall)
                    Text(if (aporte.tipo == Aporte.AHORRO) "Ahorro" else "Aportación ordinaria")
                    Text("L ${aporte.monto}")
                    Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(aporte.fechaMillis)), style = MaterialTheme.typography.bodySmall)
                    if (aporte.observaciones.isNotBlank()) Text(aporte.observaciones)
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
                            Text("${socio.nombre} · ${socio.dni}")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { elegirSocio = false }) { Text("Cerrar") } }
        )
    }
}

