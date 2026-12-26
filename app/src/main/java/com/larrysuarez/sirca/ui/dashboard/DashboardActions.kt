package com.larrysuarez.sirca.ui.dashboard

import android.net.Uri
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo

data class DashboardActions(
    val onSolicitarPrestamo: (String, String) -> Unit,
    val onEditarSolicitudPrestamo: () -> Unit,
    val onRegistrarVoto: (String, String) -> Unit,
    val onPasarAPapeleo: (String) -> Unit,
    val onDesembolsarPrestamo: (String, Long) -> Unit,
    val onRegistrarPago: (String, String, String) -> Unit,
    val onIniciarTransferencia: (String, String) -> Unit,
    val onRegistrarSaldoApertura: (String) -> Unit,
    val onConfirmarTransferencia: (String) -> Unit,
    val onCancelarTransferencia: (String) -> Unit,
    val onRealizarArqueo: (String, String) -> Unit,
    val onRegistrarSocio: (String, String, String, Cargo, CharArray) -> Unit,
    val onCambiarCargoSocio: (String, Cargo) -> Unit,
    val onCambiarEstadoSocio: (String, Boolean) -> Unit,
    val onCompartirReciboPdf: () -> Unit,
    val onCompartirReciboWhatsApp: () -> Unit,
    val onExportarLibroDiarioCsv: () -> Unit,
    val onGenerarPagarePdf: (String) -> Unit,
    val onRegistrarAporte: (String, String, String, String) -> Unit,
    val onSeleccionarActividad: (String) -> Unit,
    val onRegistrarCargoActividad: (String, String, String, Int, String, String, String) -> Unit,
    val onRegistrarPagoActividad: (String, String, String, String) -> Unit,
    val onRegistrarGastoActividad: (String, String, String, String, Long) -> Unit,
    val onAplicarRepartoActividad: (String, Boolean) -> Unit,
    val onCerrarActividad: (String) -> Unit,
    val onExportarReporteActividades: (List<ResumenActividad>) -> Unit,
    val onCrearActividad: (String, ActividadCaja.Tipo, String, Long, String, ActividadCaja.AsignacionGrupo, String) -> Unit,
    val onCrearGrupoTurno: (String, List<String>) -> Unit,
    val onActualizarGrupoTurno: (String, List<String>) -> Unit,
    val onMoverGrupoTurno: (String, Int) -> Unit,
    val onConfigurarRotacion: (Long, Boolean) -> Unit,
    val onExportarRespaldo: (Uri, CharArray) -> Unit,
    val onExportarLogs: () -> Unit,
    val onSincronizarAhora: () -> Unit = {},
    val onCerrarSesion: () -> Unit
)
