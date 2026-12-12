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
internal fun TarjetaSolicitudPendiente(
    prestamo: Prestamo,
    nombreSocio: String,
    socioId: String?,
    cargando: Boolean,
    yaEstaCargando: Boolean,
    onRegistrarVoto: (String, String) -> Unit
) {
    var montoPropuesto by remember(prestamo.id) {
        mutableStateOf(prestamo.montoSolicitado.toString())
    }
    val yaVoto = socioId != null && prestamo.aprobaciones.any { it.miembroId == socioId }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(nombreSocio, style = MaterialTheme.typography.titleSmall)
            Text("Monto solicitado: L ${prestamo.montoSolicitado}")
            Text("Plazo: ${prestamo.plazoMeses} meses")
            Text("Votos recibidos: ${prestamo.aprobaciones.size} de 2")
            prestamo.aprobaciones.forEach { voto: VotoAprobacionPrestamo ->
                Text("Propuesta registrada: L ${voto.montoPropuesto}")
            }
            if (yaVoto) {
                Text("Ya registraste tu voto para esta solicitud.")
            } else {
                OutlinedTextField(
                    value = montoPropuesto,
                    onValueChange = { montoPropuesto = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Monto que propones") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(
                    onClick = { onRegistrarVoto(prestamo.id, montoPropuesto) },
                    enabled = !cargando && montoPropuesto.isNotBlank()
                ) {
                    if (yaEstaCargando) CircularProgressIndicator()
                    else Text("Registrar voto")
                }
            }
        }
    }
}

@Composable
internal fun FormularioSolicitudPrestamo(
    cargando: Boolean,
    mensaje: String?,
    esError: Boolean,
    onSolicitar: (String, String) -> Unit,
    onEditar: () -> Unit
) {
    var monto by remember { mutableStateOf("") }
    var plazo by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Solicitar crédito", style = MaterialTheme.typography.titleMedium)
            Text(
                "La solicitud se registrará a nombre de tu usuario actual.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = monto,
                onValueChange = {
                    monto = it
                    onEditar()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Monto en lempiras") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = plazo,
                onValueChange = {
                    plazo = it
                    onEditar()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Plazo en meses") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            if (mensaje != null) {
                Text(
                    mensaje,
                    color = if (esError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = { onSolicitar(monto, plazo) },
                enabled = !cargando
                    && monto.isNotBlank()
                    && plazo.isNotBlank()
                    && (mensaje == null || esError)
            ) {
                if (cargando) CircularProgressIndicator()
                else Text("Registrar solicitud")
            }
        }
    }
}

@Composable
internal fun TarjetaPrestamo(prestamo: Prestamo) {
    val estado = when (prestamo.estado) {
        EstadoPrestamo.SOLICITADO -> "En revisión"
        EstadoPrestamo.APROBADO -> "Aprobado"
        EstadoPrestamo.EN_PAPELEO -> "En papeleo"
        EstadoPrestamo.DESEMBOLSADO -> "Desembolsado"
        EstadoPrestamo.RECHAZADO -> "Rechazado"
        EstadoPrestamo.CANCELADO -> "Pagado"
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(estado, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("Solicitado: L ${prestamo.montoSolicitado}")
            if (prestamo.estado == EstadoPrestamo.DESEMBOLSADO
                || prestamo.estado == EstadoPrestamo.CANCELADO
            ) {
                Text("Saldo pendiente: L ${prestamo.saldoPendiente}")
            }
        }
    }
}

