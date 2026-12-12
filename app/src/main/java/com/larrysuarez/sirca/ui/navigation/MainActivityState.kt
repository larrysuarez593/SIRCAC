package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.core.di.SIRCAApplication
import com.larrysuarez.sirca.core.di.AppContainer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
import com.larrysuarez.sirca.ui.reportes.ExportadorReportes
import com.larrysuarez.sirca.ui.reportes.ExportadorCsv
import com.larrysuarez.sirca.ui.reportes.GeneradorReciboPagoPdf
import com.larrysuarez.sirca.ui.reportes.ReciboPago
import com.larrysuarez.sirca.domain.model.DatosCaja
import com.larrysuarez.sirca.domain.model.EstadoPrestamo
import com.larrysuarez.sirca.domain.model.MovimientoCaja
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.domain.model.ActividadCaja
import com.larrysuarez.sirca.domain.model.CargoActividad
import com.larrysuarez.sirca.domain.model.PagoActividad
import com.larrysuarez.sirca.domain.model.GastoActividad
import com.larrysuarez.sirca.domain.model.ResumenActividad
import com.larrysuarez.sirca.domain.model.GrupoTurno
import com.larrysuarez.sirca.domain.model.ConfiguracionRotacion
import com.larrysuarez.sirca.domain.model.Prestamo
import com.larrysuarez.sirca.domain.model.TransferenciaEfectivo
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.domain.model.Socio
import com.larrysuarez.sirca.domain.security.Cargo
import com.larrysuarez.sirca.domain.model.RepositorioMovimientosCaja
import com.larrysuarez.sirca.domain.security.Permiso
import com.larrysuarez.sirca.domain.security.PoliticaDeAcceso
import com.larrysuarez.sirca.data.local.RespaldoDatosManager
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.core.util.Dinero
import com.larrysuarez.sirca.ui.theme.SIRCATheme
import com.larrysuarez.sirca.ui.dashboard.PantallaPrincipal
import com.larrysuarez.sirca.ui.onboarding.PantallaRegistroCaja
import com.larrysuarez.sirca.ui.login.LoginScreen
import com.larrysuarez.sirca.ui.login.LoginViewModel
import androidx.activity.viewModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

abstract class MainActivityState : ComponentActivity() {
    internal val loginViewModel: LoginViewModel by viewModels()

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
