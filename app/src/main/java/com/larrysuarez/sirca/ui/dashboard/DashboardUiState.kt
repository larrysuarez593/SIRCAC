package com.larrysuarez.sirca.ui.dashboard

import android.net.Uri
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.RepartoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.VotoAprobacionPrestamo
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.ui.reportes.ReciboPago

data class DashboardUiState(
    val nombreSocio: String,
    val nombreCaja: String,
    val saldoCaja: String?,
    val carteraActiva: String?,
    val proximoVencimiento: Long?,
    val cargandoProximoVencimiento: Boolean,
    val errorProximoVencimiento: Boolean,
    val prestamos: List<Prestamo>,
    val cargandoPrestamos: Boolean,
    val errorPrestamos: Boolean,
    val puedeSolicitarPrestamo: Boolean,
    val cargandoSolicitudPrestamo: Boolean,
    val mensajeSolicitudPrestamo: String?,
    val errorSolicitudPrestamo: Boolean,
    val puedeAprobarPrestamos: Boolean,
    val solicitudesPendientes: List<Prestamo>,
    val nombresSociosPorPrestamo: Map<String, String>,
    val cargandoSolicitudesPendientes: Boolean,
    val errorSolicitudesPendientes: Boolean,
    val socioIdActivo: String?,
    val cargandoVotoPrestamoId: String?,
    val mensajeVotoPrestamo: String?,
    val errorVotoPrestamo: Boolean,
    val puedeValidarExpedientes: Boolean,
    val expedientesAprobados: List<Prestamo>,
    val cargandoExpedientesAprobados: Boolean,
    val errorExpedientesAprobados: Boolean,
    val cargandoPapeleoPrestamoId: String?,
    val mensajePapeleoPrestamo: String?,
    val errorPapeleoPrestamo: Boolean,
    val puedeDesembolsarPrestamos: Boolean,
    val prestamosEnPapeleo: List<Prestamo>,
    val cargandoPrestamosEnPapeleo: Boolean,
    val errorPrestamosEnPapeleo: Boolean,
    val cargandoDesembolsoPrestamoId: String?,
    val mensajeDesembolsoPrestamo: String?,
    val errorDesembolsoPrestamo: Boolean,
    val prestamosParaCobro: List<Prestamo>,
    val cargandoPrestamosParaCobro: Boolean,
    val errorPrestamosParaCobro: Boolean,
    val cargandoPagoPrestamoId: String?,
    val mensajePagoPrestamo: String?,
    val errorPagoPrestamo: Boolean,
    val puedeCustodiar: Boolean,
    val tieneSaldoApertura: Boolean,
    val saldoCustodia: String?,
    val efectivoEnTransito: String?,
    val transferenciasCustodia: List<TransferenciaEfectivo>,
    val nombresCustodios: Map<String, String>,
    val custodiosActivos: List<Pair<String, String>>,
    val mensajeCustodia: String?,
    val errorCustodia: Boolean,
    val procesandoCustodia: Boolean,
    val puedeRegistrarArqueo: Boolean,
    val arqueosCaja: List<ArqueoCaja>,
    val nombresOperadoresArqueo: Map<String, String>,
    val cargandoArqueos: Boolean,
    val procesandoArqueo: Boolean,
    val mensajeArqueo: String?,
    val errorArqueo: Boolean,
    val puedeGestionarSocios: Boolean,
    val sociosCaja: List<Socio>,
    val cargosAsignables: List<Cargo>,
    val cargandoSociosCaja: Boolean,
    val procesandoSocio: Boolean,
    val mensajeGestionSocios: String?,
    val errorGestionSocios: Boolean,
    val movimientos: List<MovimientoCaja>,
    val ultimoReciboGenerado: ReciboPago?,
    val puedeRegistrarAhorros: Boolean,
    val aportesCaja: List<Aporte>,
    val totalAportesCaja: String?,
    val cargandoAportes: Boolean,
    val procesandoAporte: Boolean,
    val mensajeAporte: String?,
    val errorAporte: Boolean,
    val puedeGestionarActividades: Boolean,
    val actividades: List<ActividadCaja>,
    val resumenesActividad: List<ResumenActividad>,
    val gruposTurno: List<GrupoTurno>,
    val configuracionRotacion: ConfiguracionRotacion,
    val cargosActividad: List<CargoActividad>,
    val pagosActividad: List<PagoActividad>,
    val gastosActividad: List<GastoActividad>,
    val repartoActividad: RepartoActividad?,
    val cargandoDetalleActividad: Boolean,
    val cargandoActividades: Boolean,
    val procesandoActividad: Boolean,
    val mensajeActividad: String?,
    val errorActividad: Boolean,
    val puedeRespaldarDatos: Boolean,
    val procesandoRespaldo: Boolean,
    val mensajeRespaldo: String?,
    val errorRespaldo: Boolean,
    val error: String?
)
