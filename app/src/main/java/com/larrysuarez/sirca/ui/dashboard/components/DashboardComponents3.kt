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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Arqueo de caja", style = MaterialTheme.typography.titleMedium)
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

@Composable
internal fun TarjetaCustodiaEfectivo(
    socioId: String,
    tieneSaldoApertura: Boolean,
    saldo: String?,
    enTransito: String?,
    transferencias: List<TransferenciaEfectivo>,
    nombres: Map<String, String>,
    custodios: List<Pair<String, String>>,
    mensaje: String?,
    error: Boolean,
    procesando: Boolean,
    onEnviar: (String, String) -> Unit,
    onRegistrarApertura: (String) -> Unit,
    onConfirmar: (String) -> Unit,
    onCancelar: (String) -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var apertura by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Efectivo bajo tu custodia", style = MaterialTheme.typography.titleMedium)
            Text(if (saldo == null) "Saldo no disponible" else "Disponible: L $saldo")
            Text(if (enTransito == null) "En tránsito: no disponible" else "En tránsito en la caja: L $enTransito")
            if (!tieneSaldoApertura) {
                Text("Registra una sola vez el efectivo que ya tienes al iniciar el control.")
                OutlinedTextField(
                    value = apertura,
                    onValueChange = { apertura = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Saldo físico inicial (L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(onClick = { onRegistrarApertura(apertura); apertura = "" },
                    enabled = !procesando && apertura.isNotBlank()) {
                    Text("Registrar saldo inicial")
                }
            }
            if (custodios.isNotEmpty()) {
                OutlinedTextField(
                    value = monto,
                    onValueChange = { monto = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Monto a entregar (L)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                custodios.forEach { (id, nombre) ->
                    Button(onClick = { onEnviar(id, monto); monto = "" },
                        enabled = !procesando && monto.isNotBlank()) {
                        Text("Enviar efectivo a $nombre")
                    }
                }
            }
            if (mensaje != null) Text(mensaje, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            if (transferencias.isEmpty()) {
                Text("No hay transferencias registradas.")
            } else {
                transferencias.forEach { transferencia ->
                    val soyRemitente = transferencia.remitenteId == socioId
                    val contraparte = if (soyRemitente) transferencia.destinatarioId else transferencia.remitenteId
                    Text("L ${transferencia.monto} · ${if (soyRemitente) "Para" else "De"} ${nombres[contraparte] ?: "directivo"}")
                    when (transferencia.estado) {
                        TransferenciaEfectivo.Estado.PENDIENTE -> {
                            Text(if (soyRemitente) "Pendiente de confirmación del receptor" else "Efectivo pendiente de recepción")
                            if (soyRemitente) {
                                TextButton(onClick = { onCancelar(transferencia.id) }, enabled = !procesando) {
                                    Text("Cancelar si aún no entregaste el efectivo")
                                }
                            } else {
                                Button(onClick = { onConfirmar(transferencia.id) }, enabled = !procesando) {
                                    Text("Confirmar recepción")
                                }
                            }
                        }
                        TransferenciaEfectivo.Estado.RECIBIDA -> Text("Recibida")
                        TransferenciaEfectivo.Estado.CANCELADA -> Text("Cancelada")
                    }
                }
            }
        }
    }
}

