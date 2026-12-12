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
import com.larrysuarez.sirca.domain.usecase.prestamo.RegistrarPagoPrestamoUseCase
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.core.util.Dinero
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import androidx.compose.foundation.lazy.LazyListScope

internal fun LazyListScope.dashboardCreditItems(
    state: DashboardUiState,
    actions: DashboardActions,
    destinoSeleccionado: DestinoPrincipal
) {        if (destinoSeleccionado == DestinoPrincipal.CREDITOS) {
        if (state.puedeAprobarPrestamos) {
            item { Text("Solicitudes del comité", style = MaterialTheme.typography.titleMedium) }
            if (state.mensajeVotoPrestamo != null) {
                item {
                    Text(
                        state.mensajeVotoPrestamo,
                        color = if (state.errorVotoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                state.cargandoSolicitudesPendientes -> item { CircularProgressIndicator() }
                state.errorSolicitudesPendientes -> item {
                    Text("No se pudieron consultar las solicitudes.", color = MaterialTheme.colorScheme.error)
                }
                state.solicitudesPendientes.isEmpty() -> item {
                    Text("No hay solicitudes pendientes de aprobación.")
                }
                else -> items(state.solicitudesPendientes, key = { "solicitud-${it.id}" }) { solicitud ->
                    TarjetaSolicitudPendiente(
                        prestamo = solicitud,
                        nombreSocio = state.nombresSociosPorPrestamo[solicitud.id] ?: "Socio sin nombre",
                        socioId = state.socioIdActivo,
                        cargando = state.cargandoVotoPrestamoId != null,
                        yaEstaCargando = state.cargandoVotoPrestamoId == solicitud.id,
                        onRegistrarVoto = actions.onRegistrarVoto
                    )
                }
            }
        }

        if (state.puedeValidarExpedientes) {
            item { Text("Expedientes aprobados", style = MaterialTheme.typography.titleMedium) }
            if (state.mensajePapeleoPrestamo != null) {
                item {
                    Text(
                        state.mensajePapeleoPrestamo,
                        color = if (state.errorPapeleoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                state.cargandoExpedientesAprobados -> item { CircularProgressIndicator() }
                state.errorExpedientesAprobados -> item {
                    Text("No se pudieron consultar los expedientes aprobados.",
                        color = MaterialTheme.colorScheme.error)
                }
                state.expedientesAprobados.isEmpty() -> item {
                    Text("No hay expedientes aprobados por validar.")
                }
                else -> items(state.expedientesAprobados, key = { "expediente-${it.id}" }) { prestamo ->
                    TarjetaExpedienteAprobado(
                        prestamo = prestamo,
                        nombreSocio = state.nombresSociosPorPrestamo[prestamo.id] ?: "Socio sin nombre",
                        cargando = state.cargandoPapeleoPrestamoId != null,
                        yaEstaCargando = state.cargandoPapeleoPrestamoId == prestamo.id,
                        onPasarAPapeleo = actions.onPasarAPapeleo
                    )
                }
            }
        }

        if (state.puedeDesembolsarPrestamos) {
            item { Text("Créditos listos para desembolso", style = MaterialTheme.typography.titleMedium) }
            if (state.mensajeDesembolsoPrestamo != null) {
                item {
                    Text(
                        state.mensajeDesembolsoPrestamo,
                        color = if (state.errorDesembolsoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            when {
                state.cargandoPrestamosEnPapeleo -> item { CircularProgressIndicator() }
                state.errorPrestamosEnPapeleo -> item {
                    Text("No se pudieron consultar los créditos en papeleo.",
                        color = MaterialTheme.colorScheme.error)
                }
                state.prestamosEnPapeleo.isEmpty() -> item {
                    Text("No hay créditos listos para desembolso.")
                }
                else -> items(state.prestamosEnPapeleo, key = { "desembolso-${it.id}" }) { prestamo ->
                    TarjetaPrestamoEnPapeleo(
                        prestamo = prestamo,
                        nombreSocio = state.nombresSociosPorPrestamo[prestamo.id] ?: "Socio sin nombre",
                        cargando = state.cargandoDesembolsoPrestamoId != null,
                        yaEstaCargando = state.cargandoDesembolsoPrestamoId == prestamo.id,
                        onDesembolsar = actions.onDesembolsarPrestamo,
                        onGenerarPagare = actions.onGenerarPagarePdf
                    )
                }
            }
        }

        if (state.puedeDesembolsarPrestamos) {
            item { Text("Registrar pagos", style = MaterialTheme.typography.titleMedium) }
            if (state.mensajePagoPrestamo != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            state.mensajePagoPrestamo,
                            color = if (state.errorPagoPrestamo) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        if (!state.errorPagoPrestamo && state.ultimoReciboGenerado != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = actions.onCompartirReciboPdf) {
                                    Text("Ver/Compartir Recibo PDF")
                                }
                                OutlinedButton(onClick = actions.onCompartirReciboWhatsApp) {
                                    Text("WhatsApp")
                                }
                            }
                        }
                    }
                }
            }
            when {
                state.cargandoPrestamosParaCobro -> item { CircularProgressIndicator() }
                state.errorPrestamosParaCobro -> item {
                    Text("No se pudieron consultar los préstamos para cobro.",
                        color = MaterialTheme.colorScheme.error)
                }
                state.prestamosParaCobro.isEmpty() -> item {
                    Text("No hay préstamos desembolsados pendientes de pago.")
                }
                else -> items(state.prestamosParaCobro, key = { "pago-${it.id}" }) { prestamo ->
                    TarjetaPagoPrestamo(
                        prestamo = prestamo,
                        nombreSocio = state.nombresSociosPorPrestamo[prestamo.id] ?: "Socio sin nombre",
                        cargando = state.cargandoPagoPrestamoId != null,
                        yaEstaCargando = state.cargandoPagoPrestamoId == prestamo.id,
                        onRegistrarPago = actions.onRegistrarPago
                    )
                }
            }
        }

        item { Text("Mis préstamos", style = MaterialTheme.typography.titleMedium) }
        when {
            state.cargandoPrestamos -> item { CircularProgressIndicator() }
            state.errorPrestamos -> item {
                Text("No se pudieron consultar tus préstamos.", color = MaterialTheme.colorScheme.error)
            }
            state.prestamos.isEmpty() -> item {
                Text("Aún no tienes préstamos solicitados.", style = MaterialTheme.typography.bodyMedium)
            }
            else -> items(state.prestamos, key = { "prestamo-${it.id}" }) { prestamo ->
                TarjetaPrestamo(prestamo)
            }
        }

        if (state.puedeSolicitarPrestamo) {
            item {
                FormularioSolicitudPrestamo(
                    cargando = state.cargandoSolicitudPrestamo,
                    mensaje = state.mensajeSolicitudPrestamo,
                    esError = state.errorSolicitudPrestamo,
                    onSolicitar = actions.onSolicitarPrestamo,
                    onEditar = actions.onEditarSolicitudPrestamo
                )
            }
        }
        }


}
