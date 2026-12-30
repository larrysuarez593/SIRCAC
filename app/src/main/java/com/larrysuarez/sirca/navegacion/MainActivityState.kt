package com.larrysuarez.sirca.navegacion

import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.larrysuarez.sirca.core.di.AppContainer
import com.larrysuarez.sirca.core.di.SIRCAApplication
import com.larrysuarez.sirca.domain.actividades.modelo.ActividadCaja
import com.larrysuarez.sirca.domain.aportes.modelo.Aporte
import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja
import com.larrysuarez.sirca.domain.actividades.modelo.CargoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.actividades.modelo.GastoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.GrupoTurno
import com.larrysuarez.sirca.domain.caja.modelo.MovimientoCaja
import com.larrysuarez.sirca.domain.actividades.modelo.PagoActividad
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo
import com.larrysuarez.sirca.domain.actividades.modelo.RepartoActividad
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import com.larrysuarez.sirca.domain.socios.modelo.Socio
import com.larrysuarez.sirca.domain.caja.modelo.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo
import com.larrysuarez.sirca.acceso.ui.LoginViewModel
import com.larrysuarez.sirca.sincronizacion.ui.SincronizacionViewModel
import com.larrysuarez.sirca.reportes.exportacion.ReciboPago
import kotlinx.coroutines.Job
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

abstract class MainActivityState : ComponentActivity() {
    internal val authSupabase = com.larrysuarez.sirca.acceso.datos.remotos.AutenticacionSupabase()
    internal var accesoRemoto by mutableStateOf(false)
    internal val loginViewModel: LoginViewModel by viewModels()

    internal val sincronizacionViewModel: SincronizacionViewModel by viewModels {
        val container = aplicacion
        val almacenToken = container.almacenTokenDispositivo
        val programador = container.programadorSincronizacion
        SincronizacionViewModel.factory(
            tieneToken = { almacenToken.obtenerToken().isPresent },
            encolarSincronizacion = { programador.sincronizarAhora() }
        )
    }

    internal var nombreSocio by mutableStateOf<String?>(null)
    internal var nombreCaja by mutableStateOf<String?>(null)
    internal var cargando by mutableStateOf(false)
    internal var mensaje by mutableStateOf<String?>(null)
    internal var modoRegistro by mutableStateOf(false)
    internal var mensajeEsExito by mutableStateOf(false)
    internal var saldoCaja by mutableStateOf<String?>(null)
    internal var carteraActiva by mutableStateOf<String?>(null)
    internal var proximoVencimiento by mutableStateOf<Long?>(null)
    internal var cargandoProximoVencimiento by mutableStateOf(true)
    internal var errorProximoVencimiento by mutableStateOf(false)
    internal var prestamosSocio by mutableStateOf<List<Prestamo>>(emptyList())
    internal var cargandoPrestamos by mutableStateOf(true)
    internal var errorPrestamos by mutableStateOf(false)
    internal var puedeSolicitarPrestamo by mutableStateOf(false)
    internal var cargandoSolicitudPrestamo by mutableStateOf(false)
    internal var mensajeSolicitudPrestamo by mutableStateOf<String?>(null)
    internal var errorSolicitudPrestamo by mutableStateOf(false)
    internal var puedeAprobarPrestamos by mutableStateOf(false)
    internal var solicitudesPendientes by mutableStateOf<List<Prestamo>>(emptyList())
    internal var nombresSociosPorPrestamo by mutableStateOf<Map<String, String>>(emptyMap())
    internal var cargandoSolicitudesPendientes by mutableStateOf(true)
    internal var errorSolicitudesPendientes by mutableStateOf(false)
    internal var cargandoVotoPrestamoId by mutableStateOf<String?>(null)
    internal var mensajeVotoPrestamo by mutableStateOf<String?>(null)
    internal var errorVotoPrestamo by mutableStateOf(false)
    internal var puedeValidarExpedientes by mutableStateOf(false)
    internal var expedientesAprobados by mutableStateOf<List<Prestamo>>(emptyList())
    internal var cargandoExpedientesAprobados by mutableStateOf(true)
    internal var errorExpedientesAprobados by mutableStateOf(false)
    internal var cargandoPapeleoPrestamoId by mutableStateOf<String?>(null)
    internal var mensajePapeleoPrestamo by mutableStateOf<String?>(null)
    internal var errorPapeleoPrestamo by mutableStateOf(false)
    internal var puedeDesembolsarPrestamos by mutableStateOf(false)
    internal var prestamosEnPapeleo by mutableStateOf<List<Prestamo>>(emptyList())
    internal var cargandoPrestamosEnPapeleo by mutableStateOf(true)
    internal var errorPrestamosEnPapeleo by mutableStateOf(false)
    internal var cargandoDesembolsoPrestamoId by mutableStateOf<String?>(null)
    internal var mensajeDesembolsoPrestamo by mutableStateOf<String?>(null)
    internal var errorDesembolsoPrestamo by mutableStateOf(false)
    internal var prestamosParaCobro by mutableStateOf<List<Prestamo>>(emptyList())
    internal var cargandoPrestamosParaCobro by mutableStateOf(true)
    internal var errorPrestamosParaCobro by mutableStateOf(false)
    internal var cargandoPagoPrestamoId by mutableStateOf<String?>(null)
    internal var mensajePagoPrestamo by mutableStateOf<String?>(null)
    internal var errorPagoPrestamo by mutableStateOf(false)
    internal var saldoCustodia by mutableStateOf<String?>(null)
    internal var efectivoEnTransito by mutableStateOf<String?>(null)
    internal var transferenciasCustodia by mutableStateOf<List<TransferenciaEfectivo>>(emptyList())
    internal var nombresCustodios by mutableStateOf<Map<String, String>>(emptyMap())
    internal var custodiosActivos by mutableStateOf<List<Pair<String, String>>>(emptyList())
    internal var puedeCustodiar by mutableStateOf(false)
    internal var tieneSaldoApertura by mutableStateOf(false)
    internal var mensajeCustodia by mutableStateOf<String?>(null)
    internal var errorCustodia by mutableStateOf(false)
    internal var procesandoCustodia by mutableStateOf(false)
    internal var puedeRegistrarArqueo by mutableStateOf(false)
    internal var arqueosCaja by mutableStateOf<List<ArqueoCaja>>(emptyList())
    internal var nombresOperadoresArqueo by mutableStateOf<Map<String, String>>(emptyMap())
    internal var cargandoArqueos by mutableStateOf(true)
    internal var procesandoArqueo by mutableStateOf(false)
    internal var mensajeArqueo by mutableStateOf<String?>(null)
    internal var errorArqueo by mutableStateOf(false)
    internal var puedeGestionarSocios by mutableStateOf(false)
    internal var puedeRegistrarAhorros by mutableStateOf(false)
    internal var aportesCaja by mutableStateOf<List<Aporte>>(emptyList())
    internal var totalAportesCaja by mutableStateOf<String?>(null)
    internal var cargandoAportes by mutableStateOf(true)
    internal var procesandoAporte by mutableStateOf(false)
    internal var mensajeAporte by mutableStateOf<String?>(null)
    internal var errorAporte by mutableStateOf(false)
    internal var puedeGestionarActividades by mutableStateOf(false)
    internal var actividadesCaja by mutableStateOf<List<ActividadCaja>>(emptyList())
    internal var resumenesActividad by mutableStateOf<List<ResumenActividad>>(emptyList())
    internal var gruposTurno by mutableStateOf<List<GrupoTurno>>(emptyList())
    internal var configuracionRotacion by mutableStateOf(ConfiguracionRotacion(0L, false))
    internal var cargosActividad by mutableStateOf<List<CargoActividad>>(emptyList())
    internal var pagosActividad by mutableStateOf<List<PagoActividad>>(emptyList())
    internal var gastosActividad by mutableStateOf<List<GastoActividad>>(emptyList())
    internal var repartoActividad by mutableStateOf<RepartoActividad?>(null)
    internal var actividadDetalleId by mutableStateOf<String?>(null)
    internal var cargandoDetalleActividad by mutableStateOf(false)
    internal var cargandoActividades by mutableStateOf(true)
    internal var procesandoActividad by mutableStateOf(false)
    internal var mensajeActividad by mutableStateOf<String?>(null)
    internal var errorActividad by mutableStateOf(false)
    internal var sociosCaja by mutableStateOf<List<Socio>>(emptyList())
    internal var cargosAsignables by mutableStateOf<List<Cargo>>(emptyList())
    internal var cargandoSociosCaja by mutableStateOf(true)
    internal var procesandoSocio by mutableStateOf(false)
    internal var mensajeGestionSocios by mutableStateOf<String?>(null)
    internal var errorGestionSocios by mutableStateOf(false)
    internal var puedeRespaldarDatos by mutableStateOf(false)
    internal var procesandoRespaldo by mutableStateOf(false)
    internal var mensajeRespaldo by mutableStateOf<String?>(null)
    internal var errorRespaldo by mutableStateOf(false)
    internal var movimientos by mutableStateOf<List<MovimientoCaja>>(emptyList())
    internal var ultimoReciboGenerado by mutableStateOf<ReciboPago?>(null)
    internal var ultimoPdfReciboGenerado by mutableStateOf<File?>(null)
    internal var socioIdActivo: String? = null
    internal var dniActivo: String? = null
    internal var errorCaja by mutableStateOf<String?>(null)
    internal var errorLiquidez by mutableStateOf(false)
    internal var vigilanciaSesion: Job? = null
    internal var suscripcionLiquidez: AutoCloseable? = null
    internal var actividadDestruida = false
    internal val ejecutorConsultas = Executors.newSingleThreadExecutor()
    internal val handlerPrincipal = Handler(Looper.getMainLooper())
    internal val ejecutorPrincipal = Executor { tarea ->
        handlerPrincipal.post(tarea)
    }

    internal val aplicacion: AppContainer
        get() = (application as SIRCAApplication).container

}
