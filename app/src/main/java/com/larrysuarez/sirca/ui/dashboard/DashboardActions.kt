package com.larrysuarez.sirca.ui.dashboard

import android.net.Uri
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
import com.larrysuarez.sirca.domain.security.Cargo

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
    val onRegistrarCargoActividad: (String, String, String, Int, String) -> Unit,
    val onRegistrarPagoActividad: (String, String, String, String) -> Unit,
    val onRegistrarGastoActividad: (String, String, String, String, Long) -> Unit,
    val onAplicarRepartoActividad: (String, Boolean) -> Unit,
    val onExportarReporteActividades: (List<ResumenActividad>) -> Unit,
    val onCrearActividad: (String, ActividadCaja.Tipo, String, Long, String, ActividadCaja.AsignacionGrupo) -> Unit,
    val onCrearGrupoTurno: (String, List<String>) -> Unit,
    val onActualizarGrupoTurno: (String, List<String>) -> Unit,
    val onMoverGrupoTurno: (String, Int) -> Unit,
    val onConfigurarRotacion: (Long, Boolean) -> Unit,
    val onExportarRespaldo: (Uri, CharArray) -> Unit,
    val onCerrarSesion: () -> Unit
)
