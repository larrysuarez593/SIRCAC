package com.larrysuarez.sirca.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.larrysuarez.sirca.ui.components.TarjetaEstadoSeccion
import com.larrysuarez.sirca.ui.components.TarjetaSeccion
import com.larrysuarez.sirca.ui.dashboard.components.FormularioSolicitudPrestamo
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaExpedienteAprobado
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaPagoPrestamo
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaPrestamo
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaPrestamoEnPapeleo
import com.larrysuarez.sirca.ui.dashboard.components.TarjetaSolicitudPendiente

internal fun LazyListScope.dashboardCreditItems(
    state: DashboardUiState,
    actions: DashboardActions,
    destinoSeleccionado: DestinoPrincipal,
    subpantallaCreditos: SubpantallaCreditos?,
    onSeleccionarSubpantalla: (SubpantallaCreditos) -> Unit
) {
    if (destinoSeleccionado != DestinoPrincipal.CREDITOS) return

    if (subpantallaCreditos == null) {
        val opciones = buildList {
            if (state.puedeAprobarPrestamos) add(SubpantallaCreditos.SOLICITUDES_COMITE)
            if (state.puedeValidarExpedientes) add(SubpantallaCreditos.EXPEDIENTES_APROBADOS)
            if (state.puedeDesembolsarPrestamos) add(SubpantallaCreditos.LISTOS_DESEMBOLSO)
            if (state.puedeDesembolsarPrestamos) add(SubpantallaCreditos.REGISTRAR_PAGOS)
            add(SubpantallaCreditos.MIS_PRESTAMOS)
            add(SubpantallaCreditos.SOLICITAR_CREDITO)
        }
        items(opciones, key = { "menu-credito-${it.name}" }) { opcion ->
            Card(
                onClick = { onSeleccionarSubpantalla(opcion) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = opcion.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = opcion.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    if (subpantallaCreditos == SubpantallaCreditos.SOLICITUDES_COMITE && state.puedeAprobarPrestamos) {
        if (state.mensajeVotoPrestamo != null) {
            item {
                TarjetaSeccion("Solicitudes del comité") {
                    Text(
                        state.mensajeVotoPrestamo,
                        color = if (state.errorVotoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        when {
            state.cargandoSolicitudesPendientes || state.errorSolicitudesPendientes || state.solicitudesPendientes.isEmpty() -> item {
                TarjetaEstadoSeccion(
                    titulo = "Solicitudes del comité",
                    cargando = state.cargandoSolicitudesPendientes,
                    error = if (state.errorSolicitudesPendientes) "No se pudieron consultar las solicitudes." else null,
                    mensajeVacio = if (state.solicitudesPendientes.isEmpty()) "No hay solicitudes pendientes de aprobación." else null
                )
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

    if (subpantallaCreditos == SubpantallaCreditos.EXPEDIENTES_APROBADOS && state.puedeValidarExpedientes) {
        if (state.mensajePapeleoPrestamo != null) {
            item {
                TarjetaSeccion("Expedientes aprobados") {
                    Text(
                        state.mensajePapeleoPrestamo,
                        color = if (state.errorPapeleoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        when {
            state.cargandoExpedientesAprobados || state.errorExpedientesAprobados || state.expedientesAprobados.isEmpty() -> item {
                TarjetaEstadoSeccion(
                    titulo = "Expedientes aprobados",
                    cargando = state.cargandoExpedientesAprobados,
                    error = if (state.errorExpedientesAprobados) "No se pudieron consultar los expedientes aprobados." else null,
                    mensajeVacio = if (state.expedientesAprobados.isEmpty()) "No hay expedientes aprobados por validar." else null
                )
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

    if (subpantallaCreditos == SubpantallaCreditos.LISTOS_DESEMBOLSO && state.puedeDesembolsarPrestamos) {
        if (state.mensajeDesembolsoPrestamo != null) {
            item {
                TarjetaSeccion("Créditos listos para desembolso") {
                    Text(
                        state.mensajeDesembolsoPrestamo,
                        color = if (state.errorDesembolsoPrestamo) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        when {
            state.cargandoPrestamosEnPapeleo || state.errorPrestamosEnPapeleo || state.prestamosEnPapeleo.isEmpty() -> item {
                TarjetaEstadoSeccion(
                    titulo = "Créditos listos para desembolso",
                    cargando = state.cargandoPrestamosEnPapeleo,
                    error = if (state.errorPrestamosEnPapeleo) "No se pudieron consultar los créditos en papeleo." else null,
                    mensajeVacio = if (state.prestamosEnPapeleo.isEmpty()) "No hay créditos listos para desembolso." else null
                )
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

    if (subpantallaCreditos == SubpantallaCreditos.REGISTRAR_PAGOS && state.puedeDesembolsarPrestamos) {
        if (state.mensajePagoPrestamo != null) {
            item {
                TarjetaSeccion("Registrar pagos") {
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
            state.cargandoPrestamosParaCobro || state.errorPrestamosParaCobro || state.prestamosParaCobro.isEmpty() -> item {
                TarjetaEstadoSeccion(
                    titulo = "Registrar pagos",
                    cargando = state.cargandoPrestamosParaCobro,
                    error = if (state.errorPrestamosParaCobro) "No se pudieron consultar los préstamos para cobro." else null,
                    mensajeVacio = if (state.prestamosParaCobro.isEmpty()) "No hay préstamos desembolsados pendientes de pago." else null
                )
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

    if (subpantallaCreditos == SubpantallaCreditos.MIS_PRESTAMOS) {
        when {
            state.cargandoPrestamos || state.errorPrestamos || state.prestamos.isEmpty() -> item {
                TarjetaEstadoSeccion(
                    titulo = "Mis préstamos",
                    cargando = state.cargandoPrestamos,
                    error = if (state.errorPrestamos) "No se pudieron consultar tus préstamos." else null,
                    mensajeVacio = if (state.prestamos.isEmpty()) "Aún no tienes préstamos solicitados." else null
                )
            }
            else -> items(state.prestamos, key = { "prestamo-${it.id}" }) { prestamo ->
                TarjetaPrestamo(prestamo)
            }
        }
    }

    if (subpantallaCreditos == SubpantallaCreditos.SOLICITAR_CREDITO && state.puedeSolicitarPrestamo) {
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

