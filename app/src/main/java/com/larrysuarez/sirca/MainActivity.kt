package com.larrysuarez.sirca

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private var nombreSocio by mutableStateOf<String?>(null)
    private var nombreCaja by mutableStateOf<String?>(null)
    private var cargando by mutableStateOf(false)
    private var mensaje by mutableStateOf<String?>(null)
    private var modoRegistro by mutableStateOf(false)
    private var mensajeEsExito by mutableStateOf(false)
    private var saldoCaja by mutableStateOf<String?>(null)
    private var carteraActiva by mutableStateOf<String?>(null)
    private var proximoVencimiento by mutableStateOf<Long?>(null)
    private var cargandoProximoVencimiento by mutableStateOf(true)
    private var errorProximoVencimiento by mutableStateOf(false)
    private var prestamosSocio by mutableStateOf<List<Prestamo>>(emptyList())
    private var cargandoPrestamos by mutableStateOf(true)
    private var errorPrestamos by mutableStateOf(false)
    private var puedeSolicitarPrestamo by mutableStateOf(false)
    private var cargandoSolicitudPrestamo by mutableStateOf(false)
    private var mensajeSolicitudPrestamo by mutableStateOf<String?>(null)
    private var errorSolicitudPrestamo by mutableStateOf(false)
    private var puedeAprobarPrestamos by mutableStateOf(false)
    private var solicitudesPendientes by mutableStateOf<List<Prestamo>>(emptyList())
    private var nombresSociosPorPrestamo by mutableStateOf<Map<String, String>>(emptyMap())
    private var cargandoSolicitudesPendientes by mutableStateOf(true)
    private var errorSolicitudesPendientes by mutableStateOf(false)
    private var cargandoVotoPrestamoId by mutableStateOf<String?>(null)
    private var mensajeVotoPrestamo by mutableStateOf<String?>(null)
    private var errorVotoPrestamo by mutableStateOf(false)
    private var puedeValidarExpedientes by mutableStateOf(false)
    private var expedientesAprobados by mutableStateOf<List<Prestamo>>(emptyList())
    private var cargandoExpedientesAprobados by mutableStateOf(true)
    private var errorExpedientesAprobados by mutableStateOf(false)
    private var cargandoPapeleoPrestamoId by mutableStateOf<String?>(null)
    private var mensajePapeleoPrestamo by mutableStateOf<String?>(null)
    private var errorPapeleoPrestamo by mutableStateOf(false)
    private var puedeDesembolsarPrestamos by mutableStateOf(false)
    private var prestamosEnPapeleo by mutableStateOf<List<Prestamo>>(emptyList())
    private var cargandoPrestamosEnPapeleo by mutableStateOf(true)
    private var errorPrestamosEnPapeleo by mutableStateOf(false)
    private var cargandoDesembolsoPrestamoId by mutableStateOf<String?>(null)
    private var mensajeDesembolsoPrestamo by mutableStateOf<String?>(null)
    private var errorDesembolsoPrestamo by mutableStateOf(false)
    private var prestamosParaCobro by mutableStateOf<List<Prestamo>>(emptyList())
    private var cargandoPrestamosParaCobro by mutableStateOf(true)
    private var errorPrestamosParaCobro by mutableStateOf(false)
    private var cargandoPagoPrestamoId by mutableStateOf<String?>(null)
    private var mensajePagoPrestamo by mutableStateOf<String?>(null)
    private var errorPagoPrestamo by mutableStateOf(false)
    private var saldoCustodia by mutableStateOf<String?>(null)
    private var efectivoEnTransito by mutableStateOf<String?>(null)
    private var transferenciasCustodia by mutableStateOf<List<TransferenciaEfectivo>>(emptyList())
    private var nombresCustodios by mutableStateOf<Map<String, String>>(emptyMap())
    private var custodiosActivos by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var puedeCustodiar by mutableStateOf(false)
    private var tieneSaldoApertura by mutableStateOf(false)
    private var mensajeCustodia by mutableStateOf<String?>(null)
    private var errorCustodia by mutableStateOf(false)
    private var procesandoCustodia by mutableStateOf(false)
    private var puedeRegistrarArqueo by mutableStateOf(false)
    private var arqueosCaja by mutableStateOf<List<ArqueoCaja>>(emptyList())
    private var nombresOperadoresArqueo by mutableStateOf<Map<String, String>>(emptyMap())
    private var cargandoArqueos by mutableStateOf(true)
    private var procesandoArqueo by mutableStateOf(false)
    private var mensajeArqueo by mutableStateOf<String?>(null)
    private var errorArqueo by mutableStateOf(false)
    private var puedeGestionarSocios by mutableStateOf(false)
    private var puedeRegistrarAhorros by mutableStateOf(false)
    private var aportesCaja by mutableStateOf<List<Aporte>>(emptyList())
    private var totalAportesCaja by mutableStateOf<String?>(null)
    private var cargandoAportes by mutableStateOf(true)
    private var procesandoAporte by mutableStateOf(false)
    private var mensajeAporte by mutableStateOf<String?>(null)
    private var errorAporte by mutableStateOf(false)
    private var puedeGestionarActividades by mutableStateOf(false)
    private var actividadesCaja by mutableStateOf<List<ActividadCaja>>(emptyList())
    private var resumenesActividad by mutableStateOf<List<ResumenActividad>>(emptyList())
    private var gruposTurno by mutableStateOf<List<GrupoTurno>>(emptyList())
    private var configuracionRotacion by mutableStateOf(ConfiguracionRotacion(0L, false))
    private var cargosActividad by mutableStateOf<List<CargoActividad>>(emptyList())
    private var pagosActividad by mutableStateOf<List<PagoActividad>>(emptyList())
    private var gastosActividad by mutableStateOf<List<GastoActividad>>(emptyList())
    private var actividadDetalleId by mutableStateOf<String?>(null)
    private var cargandoDetalleActividad by mutableStateOf(false)
    private var cargandoActividades by mutableStateOf(true)
    private var procesandoActividad by mutableStateOf(false)
    private var mensajeActividad by mutableStateOf<String?>(null)
    private var errorActividad by mutableStateOf(false)
    private var sociosCaja by mutableStateOf<List<Socio>>(emptyList())
    private var cargosAsignables by mutableStateOf<List<Cargo>>(emptyList())
    private var cargandoSociosCaja by mutableStateOf(true)
    private var procesandoSocio by mutableStateOf(false)
    private var mensajeGestionSocios by mutableStateOf<String?>(null)
    private var errorGestionSocios by mutableStateOf(false)
    private var puedeRespaldarDatos by mutableStateOf(false)
    private var procesandoRespaldo by mutableStateOf(false)
    private var mensajeRespaldo by mutableStateOf<String?>(null)
    private var errorRespaldo by mutableStateOf(false)
    private var movimientos by mutableStateOf<List<MovimientoCaja>>(emptyList())
    private var ultimoReciboGenerado by mutableStateOf<ReciboPago?>(null)
    private var ultimoPdfReciboGenerado by mutableStateOf<File?>(null)
    private var socioIdActivo: String? = null
    private var errorCaja by mutableStateOf<String?>(null)
    private var errorLiquidez by mutableStateOf(false)
    private var vigilanciaSesion: Job? = null
    private var suscripcionLiquidez: AutoCloseable? = null
    private var actividadDestruida = false
    private val ejecutorConsultas = Executors.newSingleThreadExecutor()
    private val handlerPrincipal = Handler(Looper.getMainLooper())
    private val ejecutorPrincipal = Executor { tarea ->
        handlerPrincipal.post(tarea)
    }

    private val aplicacion: SIRCAApplication
        get() = application as SIRCAApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SIRCATheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val socio = nombreSocio
                    val caja = nombreCaja
                    if (modoRegistro) {
                        PantallaRegistroCaja(
                            cargando = cargando,
                            mensaje = mensaje,
                            modifier = Modifier.padding(innerPadding),
                            onCancelar = {
                                modoRegistro = false
                                mensaje = null
                                mensajeEsExito = false
                            },
                            onRegistrar = ::registrarCajaInicial
                        )
                    } else if (socio != null && caja != null) {
                        PantallaPrincipal(
                            nombreSocio = socio,
                            nombreCaja = caja,
                            saldoCaja = saldoCaja,
                            carteraActiva = carteraActiva,
                            proximoVencimiento = proximoVencimiento,
                            cargandoProximoVencimiento = cargandoProximoVencimiento,
                            errorProximoVencimiento = errorProximoVencimiento,
                            prestamos = prestamosSocio,
                            cargandoPrestamos = cargandoPrestamos,
                            errorPrestamos = errorPrestamos,
                            puedeSolicitarPrestamo = puedeSolicitarPrestamo,
                            cargandoSolicitudPrestamo = cargandoSolicitudPrestamo,
                            mensajeSolicitudPrestamo = mensajeSolicitudPrestamo,
                            errorSolicitudPrestamo = errorSolicitudPrestamo,
                            onSolicitarPrestamo = ::solicitarPrestamo,
                            onEditarSolicitudPrestamo = ::limpiarMensajeSolicitudPrestamo,
                            puedeAprobarPrestamos = puedeAprobarPrestamos,
                            solicitudesPendientes = solicitudesPendientes,
                            nombresSociosPorPrestamo = nombresSociosPorPrestamo,
                            cargandoSolicitudesPendientes = cargandoSolicitudesPendientes,
                            errorSolicitudesPendientes = errorSolicitudesPendientes,
                            socioIdActivo = socioIdActivo,
                            cargandoVotoPrestamoId = cargandoVotoPrestamoId,
                            mensajeVotoPrestamo = mensajeVotoPrestamo,
                            errorVotoPrestamo = errorVotoPrestamo,
                            onRegistrarVoto = ::registrarVotoPrestamo,
                            puedeValidarExpedientes = puedeValidarExpedientes,
                            expedientesAprobados = expedientesAprobados,
                            cargandoExpedientesAprobados = cargandoExpedientesAprobados,
                            errorExpedientesAprobados = errorExpedientesAprobados,
                            cargandoPapeleoPrestamoId = cargandoPapeleoPrestamoId,
                            mensajePapeleoPrestamo = mensajePapeleoPrestamo,
                            errorPapeleoPrestamo = errorPapeleoPrestamo,
                            onPasarAPapeleo = ::pasarPrestamoAPapeleo,
                            puedeDesembolsarPrestamos = puedeDesembolsarPrestamos,
                            prestamosEnPapeleo = prestamosEnPapeleo,
                            cargandoPrestamosEnPapeleo = cargandoPrestamosEnPapeleo,
                            errorPrestamosEnPapeleo = errorPrestamosEnPapeleo,
                            cargandoDesembolsoPrestamoId = cargandoDesembolsoPrestamoId,
                            mensajeDesembolsoPrestamo = mensajeDesembolsoPrestamo,
                            errorDesembolsoPrestamo = errorDesembolsoPrestamo,
                            onDesembolsarPrestamo = ::desembolsarPrestamo,
                            prestamosParaCobro = prestamosParaCobro,
                            cargandoPrestamosParaCobro = cargandoPrestamosParaCobro,
                            errorPrestamosParaCobro = errorPrestamosParaCobro,
                            cargandoPagoPrestamoId = cargandoPagoPrestamoId,
                            mensajePagoPrestamo = mensajePagoPrestamo,
                            errorPagoPrestamo = errorPagoPrestamo,
                            onRegistrarPago = ::registrarPagoPrestamo,
                            puedeCustodiar = puedeCustodiar,
                            tieneSaldoApertura = tieneSaldoApertura,
                            saldoCustodia = saldoCustodia,
                            efectivoEnTransito = efectivoEnTransito,
                            transferenciasCustodia = transferenciasCustodia,
                            nombresCustodios = nombresCustodios,
                            custodiosActivos = custodiosActivos,
                            mensajeCustodia = mensajeCustodia,
                            errorCustodia = errorCustodia,
                            procesandoCustodia = procesandoCustodia,
                            onIniciarTransferencia = ::iniciarTransferenciaEfectivo,
                            onRegistrarSaldoApertura = ::registrarSaldoAperturaEfectivo,
                            onConfirmarTransferencia = ::confirmarTransferenciaEfectivo,
                            onCancelarTransferencia = ::cancelarTransferenciaEfectivo,
                            puedeRegistrarArqueo = puedeRegistrarArqueo,
                            arqueosCaja = arqueosCaja,
                            nombresOperadoresArqueo = nombresOperadoresArqueo,
                            cargandoArqueos = cargandoArqueos,
                            procesandoArqueo = procesandoArqueo,
                            mensajeArqueo = mensajeArqueo,
                            errorArqueo = errorArqueo,
                            onRealizarArqueo = ::realizarArqueo,
                            puedeGestionarSocios = puedeGestionarSocios,
                            sociosCaja = sociosCaja,
                            cargosAsignables = cargosAsignables,
                            cargandoSociosCaja = cargandoSociosCaja,
                            procesandoSocio = procesandoSocio,
                            mensajeGestionSocios = mensajeGestionSocios,
                            errorGestionSocios = errorGestionSocios,
                            onRegistrarSocio = ::registrarSocio,
                            onCambiarCargoSocio = ::cambiarCargoSocio,
                            onCambiarEstadoSocio = ::cambiarEstadoSocio,
                            movimientos = movimientos,
                            ultimoReciboGenerado = ultimoReciboGenerado,
                            onCompartirReciboPdf = ::compartirReciboPdf,
                            onCompartirReciboWhatsApp = ::compartirReciboWhatsApp,
                            onExportarLibroDiarioCsv = ::exportarLibroDiarioCsv,
                            onGenerarPagarePdf = ::generarPagarePdf,
                            puedeRegistrarAhorros = puedeRegistrarAhorros,
                            aportesCaja = aportesCaja,
                            totalAportesCaja = totalAportesCaja,
                            cargandoAportes = cargandoAportes,
                            procesandoAporte = procesandoAporte,
                            mensajeAporte = mensajeAporte,
                            errorAporte = errorAporte,
                            onRegistrarAporte = ::registrarAporte,
                            puedeGestionarActividades = puedeGestionarActividades,
                            actividades = actividadesCaja,
                            resumenesActividad = resumenesActividad,
                            gruposTurno = gruposTurno,
                            configuracionRotacion = configuracionRotacion,
                            cargosActividad = cargosActividad,
                            pagosActividad = pagosActividad,
                            gastosActividad = gastosActividad,
                            cargandoDetalleActividad = cargandoDetalleActividad,
                            cargandoActividades = cargandoActividades,
                            procesandoActividad = procesandoActividad,
                            mensajeActividad = mensajeActividad,
                            errorActividad = errorActividad,
                            onSeleccionarActividad = ::seleccionarActividad,
                            onRegistrarCargoActividad = ::registrarCargoActividad,
                            onRegistrarPagoActividad = ::registrarPagoActividad,
                            onRegistrarGastoActividad = ::registrarGastoActividad,
                            onExportarReporteActividades = ::exportarReporteActividades,
                            onCrearActividad = ::crearActividad,
                            onCrearGrupoTurno = ::crearGrupoTurno,
                            onActualizarGrupoTurno = ::actualizarGrupoTurno,
                            onMoverGrupoTurno = ::moverGrupoTurno,
                            onConfigurarRotacion = ::configurarRotacion,
                            puedeRespaldarDatos = puedeRespaldarDatos,
                            procesandoRespaldo = procesandoRespaldo,
                            mensajeRespaldo = mensajeRespaldo,
                            errorRespaldo = errorRespaldo,
                            onExportarRespaldo = ::exportarRespaldo,
                            error = errorCaja,
                            modifier = Modifier.padding(innerPadding),
                            onCerrarSesion = ::cerrarSesion
                        )
                    } else {
                        PantallaLogin(
                            cargando = cargando,
                            restaurando = procesandoRespaldo,
                            mensaje = mensaje,
                            mensajeEsExito = mensajeEsExito,
                            modifier = Modifier.padding(innerPadding),
                            onIngresar = ::iniciarSesion,
                            onRestaurar = ::restaurarRespaldo,
                            onMostrarRegistro = {
                                modoRegistro = true
                                mensaje = null
                                mensajeEsExito = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (nombreSocio != null
            && !aplicacion.gestorSesion.registrarActividad(SystemClock.elapsedRealtime())
        ) {
            cerrarSesion()
            mensaje = "La sesión se cerró por inactividad. Ingresa de nuevo."
        }
    }

    override fun onDestroy() {
        actividadDestruida = true
        cerrarObservacionLiquidez()
        ejecutorConsultas.shutdownNow()
        super.onDestroy()
    }

    private fun iniciarSesion(dni: String, caja: String, pin: CharArray) {
        if (cargando) {
            pin.fill('\u0000')
            return
        }
        cargando = true
        mensaje = null
        mensajeEsExito = false
        lifecycleScope.launch {
            val resultado = try {
                withContext(Dispatchers.IO) {
                    aplicacion.autenticarSocioUseCase.ejecutar(
                        dni,
                        caja,
                        pin,
                        System.currentTimeMillis(),
                        SystemClock.elapsedRealtime()
                    )
                }
            } catch (error: RuntimeException) {
                pin.fill('\u0000')
                null
            }
            cargando = false
            if (resultado == null) {
                mensaje = "No se pudo completar el acceso. Intenta de nuevo."
                return@launch
            }
            when (resultado.tipo) {
                AutenticarSocioUseCase.TipoResultado.AUTENTICADO -> {
                    nombreSocio = resultado.nombreSocio
                    nombreCaja = resultado.nombreCaja
                    val socioId = aplicacion.gestorSesion
                        .obtenerSesionActiva(SystemClock.elapsedRealtime())
                        .orElseThrow { IllegalStateException("La sesión no está disponible") }
                        .getSocioId()
                    socioIdActivo = socioId
                    observarCajaActiva(resultado.nombreCaja, socioId)
                    vigilarVencimientoSesion()
                }
                AutenticarSocioUseCase.TipoResultado.BLOQUEADO -> {
                    val segundos = (resultado.esperaRestanteMillis + 999L) / 1000L
                    mensaje = "Demasiados intentos. Intenta de nuevo en $segundos s."
                }
                AutenticarSocioUseCase.TipoResultado.CREDENCIALES_INVALIDAS -> {
                    mensaje = "No se pudo iniciar sesión. Revisa el documento, la caja y el PIN."
                }
            }
        }
    }

    private fun cerrarSesion() {
        cerrarObservacionLiquidez()
        vigilanciaSesion?.cancel()
        vigilanciaSesion = null
        aplicacion.gestorSesion.cerrar()
        nombreSocio = null
        nombreCaja = null
        socioIdActivo = null
        mensaje = null
        mensajeEsExito = false
        saldoCaja = null
        carteraActiva = null
        proximoVencimiento = null
        cargandoProximoVencimiento = false
        errorProximoVencimiento = false
        prestamosSocio = emptyList()
        cargandoPrestamos = false
        errorPrestamos = false
        puedeSolicitarPrestamo = false
        cargandoSolicitudPrestamo = false
        mensajeSolicitudPrestamo = null
        errorSolicitudPrestamo = false
        puedeAprobarPrestamos = false
        solicitudesPendientes = emptyList()
        nombresSociosPorPrestamo = emptyMap()
        cargandoSolicitudesPendientes = false
        errorSolicitudesPendientes = false
        cargandoVotoPrestamoId = null
        mensajeVotoPrestamo = null
        errorVotoPrestamo = false
        puedeValidarExpedientes = false
        expedientesAprobados = emptyList()
        cargandoExpedientesAprobados = false
        errorExpedientesAprobados = false
        cargandoPapeleoPrestamoId = null
        mensajePapeleoPrestamo = null
        errorPapeleoPrestamo = false
        puedeDesembolsarPrestamos = false
        prestamosEnPapeleo = emptyList()
        cargandoPrestamosEnPapeleo = false
        errorPrestamosEnPapeleo = false
        cargandoDesembolsoPrestamoId = null
        mensajeDesembolsoPrestamo = null
        errorDesembolsoPrestamo = false
        prestamosParaCobro = emptyList()
        cargandoPrestamosParaCobro = false
        errorPrestamosParaCobro = false
        cargandoPagoPrestamoId = null
        mensajePagoPrestamo = null
        errorPagoPrestamo = false
        saldoCustodia = null
        efectivoEnTransito = null
        transferenciasCustodia = emptyList()
        nombresCustodios = emptyMap()
        custodiosActivos = emptyList()
        puedeCustodiar = false
        tieneSaldoApertura = false
        mensajeCustodia = null
        errorCustodia = false
        procesandoCustodia = false
        puedeRegistrarArqueo = false
        arqueosCaja = emptyList()
        nombresOperadoresArqueo = emptyMap()
        cargandoArqueos = false
        procesandoArqueo = false
        mensajeArqueo = null
        errorArqueo = false
        puedeGestionarSocios = false
        puedeRegistrarAhorros = false
        puedeGestionarActividades = false
        actividadesCaja = emptyList()
        resumenesActividad = emptyList()
        gruposTurno = emptyList()
        configuracionRotacion = ConfiguracionRotacion(0L, false)
        cargosActividad = emptyList()
        pagosActividad = emptyList()
        gastosActividad = emptyList()
        actividadDetalleId = null
        cargandoDetalleActividad = false
        cargandoActividades = false
        procesandoActividad = false
        mensajeActividad = null
        errorActividad = false
        aportesCaja = emptyList()
        totalAportesCaja = null
        cargandoAportes = false
        procesandoAporte = false
        mensajeAporte = null
        errorAporte = false
        sociosCaja = emptyList()
        cargosAsignables = emptyList()
        cargandoSociosCaja = false
        procesandoSocio = false
        mensajeGestionSocios = null
        errorGestionSocios = false
        puedeRespaldarDatos = false
        procesandoRespaldo = false
        mensajeRespaldo = null
        errorRespaldo = false
        movimientos = emptyList()
        errorCaja = null
        errorLiquidez = false
    }

    private fun registrarCajaInicial(
        datos: DatosCaja,
        dni: String,
        nombrePresidente: String,
        telefonoPresidente: String,
        pin: CharArray
    ) {
        if (cargando) {
            pin.fill('\u0000')
            return
        }
        cargando = true
        mensaje = null
        mensajeEsExito = false
        lifecycleScope.launch {
            val error = try {
                withContext(Dispatchers.IO) {
                    aplicacion.registrarCajaInicialUseCase.ejecutar(
                        datos,
                        dni,
                        nombrePresidente,
                        telefonoPresidente,
                        pin,
                        System.currentTimeMillis()
                    )
                }
                null
            } catch (exception: RuntimeException) {
                pin.fill('\u0000')
                exception
            }
            cargando = false
            if (error == null) {
                modoRegistro = false
                mensaje = "Caja creada. Ingresa con el documento, nombre de caja y PIN registrados."
                mensajeEsExito = true
            } else {
                mensaje = error.message ?: "No se pudo completar el registro inicial."
            }
        }
    }

    private fun vigilarVencimientoSesion() {
        vigilanciaSesion?.cancel()
        vigilanciaSesion = lifecycleScope.launch {
            while (true) {
                delay(10_000L)
                if (aplicacion.gestorSesion.obtenerSesionActiva(SystemClock.elapsedRealtime()).isEmpty) {
                    cerrarSesion()
                    mensaje = "La sesión se cerró por inactividad. Ingresa de nuevo."
                    break
                }
            }
        }
    }

    private fun observarCajaActiva(caja: String, socioId: String) {
        cerrarObservacionLiquidez()
        saldoCaja = null
        carteraActiva = null
        proximoVencimiento = null
        cargandoProximoVencimiento = true
        errorProximoVencimiento = false
        prestamosSocio = emptyList()
        cargandoPrestamos = true
        errorPrestamos = false
        puedeSolicitarPrestamo = false
        mensajeSolicitudPrestamo = null
        errorSolicitudPrestamo = false
        puedeAprobarPrestamos = false
        solicitudesPendientes = emptyList()
        nombresSociosPorPrestamo = emptyMap()
        cargandoSolicitudesPendientes = true
        errorSolicitudesPendientes = false
        cargandoVotoPrestamoId = null
        mensajeVotoPrestamo = null
        errorVotoPrestamo = false
        puedeValidarExpedientes = false
        expedientesAprobados = emptyList()
        cargandoExpedientesAprobados = true
        errorExpedientesAprobados = false
        cargandoPapeleoPrestamoId = null
        mensajePapeleoPrestamo = null
        errorPapeleoPrestamo = false
        puedeDesembolsarPrestamos = false
        prestamosEnPapeleo = emptyList()
        cargandoPrestamosEnPapeleo = true
        errorPrestamosEnPapeleo = false
        cargandoDesembolsoPrestamoId = null
        mensajeDesembolsoPrestamo = null
        errorDesembolsoPrestamo = false
        prestamosParaCobro = emptyList()
        cargandoPrestamosParaCobro = true
        errorPrestamosParaCobro = false
        cargandoPagoPrestamoId = null
        mensajePagoPrestamo = null
        errorPagoPrestamo = false
        saldoCustodia = null
        efectivoEnTransito = null
        transferenciasCustodia = emptyList()
        nombresCustodios = emptyMap()
        custodiosActivos = emptyList()
        puedeCustodiar = false
        tieneSaldoApertura = false
        mensajeCustodia = null
        errorCustodia = false
        procesandoCustodia = false
        puedeRegistrarArqueo = false
        arqueosCaja = emptyList()
        nombresOperadoresArqueo = emptyMap()
        cargandoArqueos = true
        procesandoArqueo = false
        mensajeArqueo = null
        errorArqueo = false
        puedeGestionarSocios = false
        puedeRegistrarAhorros = false
        puedeGestionarActividades = false
        actividadesCaja = emptyList()
        resumenesActividad = emptyList()
        gruposTurno = emptyList()
        configuracionRotacion = ConfiguracionRotacion(0L, false)
        cargosActividad = emptyList()
        pagosActividad = emptyList()
        gastosActividad = emptyList()
        actividadDetalleId = null
        cargandoDetalleActividad = false
        cargandoActividades = true
        procesandoActividad = false
        mensajeActividad = null
        errorActividad = false
        aportesCaja = emptyList()
        totalAportesCaja = null
        cargandoAportes = true
        procesandoAporte = false
        mensajeAporte = null
        errorAporte = false
        sociosCaja = emptyList()
        cargosAsignables = emptyList()
        cargandoSociosCaja = true
        procesandoSocio = false
        mensajeGestionSocios = null
        errorGestionSocios = false
        puedeRespaldarDatos = false
        mensajeRespaldo = null
        errorRespaldo = false
        movimientos = emptyList()
        errorCaja = null
        errorLiquidez = false
        suscripcionLiquidez = aplicacion.repositorioMovimientosCaja.observarLiquidezCaja(
            caja,
            ejecutorConsultas,
            ejecutorPrincipal,
            object : RepositorioMovimientosCaja.ObservadorLiquidezCaja {
                override fun alActualizar(saldo: Dinero) {
                    if (actividadDestruida || nombreCaja != caja || socioIdActivo != socioId) return
                    saldoCaja = saldo.toString()
                    errorLiquidez = false
                    cargarDatosCaja(caja, socioId)
                }

                override fun alError(error: RuntimeException) {
                    if (!actividadDestruida && nombreCaja == caja && socioIdActivo == socioId) {
                        errorLiquidez = true
                        cargarDatosCaja(caja, socioId)
                    }
                }
            }
        )
    }

    private fun cargarDatosCaja(caja: String, socioId: String) {
        ejecutorConsultas.execute {
            var historial = emptyList<MovimientoCaja>()
            var saldoCartera: String? = null
            var siguienteFecha: Long? = null
            var errorProximo = false
            var prestamos = emptyList<Prestamo>()
            var errorPrestamosLocal = false
            var puedeSolicitar = false
            var puedeAprobar = false
            var puedeValidar = false
            var puedeDesembolsar = false
            var saldoDeCustodia: String? = null
            var enTransito: String? = null
            var historialCustodia = emptyList<TransferenciaEfectivo>()
            var custodios = emptyList<Pair<String, String>>()
            var nombresCustodiosCaja = emptyMap<String, String>()
            var aperturaRegistrada = false
            var errorCustodiaLocal = false
            var puedeArqueo = false
            var arqueosRecientes = emptyList<ArqueoCaja>()
            var nombresOperadores = emptyMap<String, String>()
            var errorArqueosLocal = false
            var puedeGestion = false
            var puedeAhorro = false
            var puedeActividades = false
            var actividades = emptyList<ActividadCaja>()
            var resumenes = emptyList<ResumenActividad>()
            var grupos = emptyList<GrupoTurno>()
            var configRotacion = ConfiguracionRotacion(0L, false)
            var errorActividadesLocal = false
            var puedeRespaldar = false
            var miembrosCaja = emptyList<Socio>()
            var cargosPermitidos = emptyList<Cargo>()
            var errorSociosLocal = false
            var solicitudesPorAprobar = emptyList<Prestamo>()
            var errorSolicitudes = false
            var prestamosAprobados = emptyList<Prestamo>()
            var errorExpedientes = false
            var prestamosListosParaDesembolso = emptyList<Prestamo>()
            var errorDesembolsos = false
            var prestamosDesembolsados = emptyList<Prestamo>()
            var errorPagos = false
            var nombresSocios = emptyMap<String, String>()
            val errores = mutableListOf<String>()
            try {
                historial = aplicacion.repositorioMovimientosCaja.listarPorCaja(caja, 30)
            } catch (exception: RuntimeException) {
                errores.add("No se pudo cargar el historial de movimientos.")
            }
            try {
                saldoCartera = aplicacion.repositorioPrestamos
                    .calcularCarteraActivaCaja(caja)
                    .toString()
            } catch (exception: RuntimeException) {
                errores.add("No se pudo calcular la cartera activa.")
            }
            try {
                prestamos = aplicacion.repositorioPrestamos.listarPorSocio(socioId)
            } catch (exception: RuntimeException) {
                errorPrestamosLocal = true
                errores.add("No se pudieron consultar tus préstamos.")
            }
            try {
                val cargo = aplicacion.repositorioSocios.obtenerCargoActivo(socioId).orElse(null)
                puedeSolicitar = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_PRESTAMOS)
                puedeAprobar = PoliticaDeAcceso.puede(cargo, Permiso.APROBAR_CREDITO)
                puedeValidar = PoliticaDeAcceso.puede(cargo, Permiso.VALIDAR_EXPEDIENTE)
                puedeDesembolsar = PoliticaDeAcceso.puede(cargo, Permiso.CUSTODIAR_EFECTIVO)
                puedeArqueo = PoliticaDeAcceso.puede(cargo, Permiso.VER_REPORTES)
                puedeGestion = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_SOCIOS)
                puedeAhorro = PoliticaDeAcceso.puede(cargo, Permiso.REGISTRAR_AHORROS)
                puedeActividades = PoliticaDeAcceso.puede(cargo, Permiso.GESTIONAR_ACTIVIDADES)
                puedeRespaldar = PoliticaDeAcceso.puede(cargo, Permiso.RESPALDAR_DATOS)
                if (puedeGestion && cargo != null) {
                    cargosPermitidos = Cargo.values().filter {
                        PoliticaDeAcceso.puedeAsignarCargo(cargo, it)
                    }
                }
            } catch (exception: RuntimeException) {
                puedeSolicitar = false
                puedeAprobar = false
                puedeValidar = false
                puedeDesembolsar = false
                puedeAhorro = false
                puedeActividades = false
                puedeRespaldar = false
                errores.add("No se pudieron verificar tus permisos.")
            }
            if (puedeGestion) {
                try {
                    miembrosCaja = aplicacion.repositorioSocios.listarPorCaja(caja)
                } catch (exception: RuntimeException) {
                    errorSociosLocal = true
                    errores.add("No se pudo cargar el catálogo de socios.")
                }
            }
            var aportesRecientes = emptyList<Aporte>()
            var totalAportes: String? = null
            var errorAportesLocal = false
            if (puedeAhorro) {
                try {
                    aportesRecientes = aplicacion.repositorioAportes.listarPorCaja(caja, 30)
                    totalAportes = aplicacion.repositorioAportes.totalPorCaja(caja).toString()
                } catch (exception: RuntimeException) {
                    errorAportesLocal = true
                    errores.add("No se pudo consultar el historial de ahorros.")
                }
            }
            if (puedeActividades) {
                try {
                    resumenes = aplicacion.repositorioActividades.listarResumenPorCaja(caja)
                    actividades = resumenes.map { it.actividad }
                    grupos = aplicacion.repositorioGrupos.listar(caja)
                    configRotacion = aplicacion.repositorioGrupos.obtenerConfiguracion(caja)
                } catch (exception: RuntimeException) {
                    errorActividadesLocal = true
                    errores.add("No se pudieron cargar las actividades.")
                }
            }
            if (puedeArqueo) {
                try {
                    arqueosRecientes = aplicacion.repositorioArqueosCaja.listarPorCaja(caja, 20)
                    nombresOperadores = arqueosRecientes.associate { arqueo ->
                        arqueo.realizadoPor to aplicacion.repositorioSocios.obtenerPorId(arqueo.realizadoPor)
                            .map { it.nombre }.orElse("Directivo")
                    }
                } catch (exception: RuntimeException) {
                    errorArqueosLocal = true
                    errores.add("No se pudo consultar el historial de arqueos.")
                }
            }
            if (puedeDesembolsar) {
                try {
                    aperturaRegistrada = aplicacion.repositorioCustodiaEfectivo
                        .tieneSaldoApertura(caja, socioId)
                    saldoDeCustodia = aplicacion.repositorioCustodiaEfectivo
                        .calcularSaldoDisponible(caja, socioId).toString()
                    enTransito = aplicacion.repositorioCustodiaEfectivo
                        .calcularEfectivoEnTransito(caja).toString()
                    historialCustodia = aplicacion.repositorioCustodiaEfectivo
                        .listarPorCustodio(caja, socioId)
                    val activos = aplicacion.repositorioSocios.listarCustodiosActivosPorCaja(caja)
                    custodios = activos.filter { it.id != socioId }.map { it.id to it.nombre }
                    nombresCustodiosCaja = activos.associate { it.id to it.nombre }
                } catch (exception: RuntimeException) {
                    errorCustodiaLocal = true
                    errores.add("No se pudo cargar la custodia de efectivo.")
                }
            }
            if (puedeAprobar || puedeValidar || puedeDesembolsar) {
                try {
                    val prestamosCaja = aplicacion.repositorioPrestamos.listarPorCaja(caja)
                    if (puedeAprobar) {
                        solicitudesPorAprobar = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.SOLICITADO }
                    }
                    if (puedeValidar) {
                        prestamosAprobados = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.APROBADO }
                    }
                    if (puedeDesembolsar) {
                        prestamosListosParaDesembolso = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.EN_PAPELEO }
                        prestamosDesembolsados = prestamosCaja
                            .filter { it.estado == EstadoPrestamo.DESEMBOLSADO }
                    }
                    val prestamosARevisar = solicitudesPorAprobar +
                        prestamosAprobados +
                        prestamosListosParaDesembolso +
                        prestamosDesembolsados
                    nombresSocios = prestamosARevisar.associate { prestamo ->
                        val nombre = try {
                            aplicacion.repositorioSocios.obtenerPorId(prestamo.socioId)
                                .map { it.nombre }
                                .orElse("Socio sin nombre")
                        } catch (exception: RuntimeException) {
                            "Socio sin nombre"
                        }
                        prestamo.id to nombre
                    }
                } catch (exception: RuntimeException) {
                    if (puedeAprobar) {
                        errorSolicitudes = true
                        errores.add("No se pudieron cargar las solicitudes del comité.")
                    }
                    if (puedeValidar) {
                        errorExpedientes = true
                        errores.add("No se pudieron cargar los expedientes aprobados.")
                    }
                    if (puedeDesembolsar) {
                        errorDesembolsos = true
                        errorPagos = true
                        errores.add("No se pudieron cargar los préstamos listos para desembolso.")
                    }
                }
            }
            try {
                siguienteFecha = aplicacion.repositorioPrestamos
                    .obtenerProximoVencimientoPorSocio(socioId)
                    .map { it.proximoVencimiento }
                    .orElse(null)
            } catch (exception: RuntimeException) {
                errorProximo = true
                errores.add("No se pudo consultar el próximo vencimiento.")
            }
            ejecutorPrincipal.execute {
                if (!actividadDestruida && nombreCaja == caja && socioIdActivo == socioId) {
                    movimientos = historial
                    carteraActiva = saldoCartera
                    proximoVencimiento = siguienteFecha
                    cargandoProximoVencimiento = false
                    errorProximoVencimiento = errorProximo
                    prestamosSocio = prestamos
                    cargandoPrestamos = false
                    errorPrestamos = errorPrestamosLocal
                    puedeSolicitarPrestamo = puedeSolicitar
                    puedeAprobarPrestamos = puedeAprobar
                    puedeValidarExpedientes = puedeValidar
                    puedeDesembolsarPrestamos = puedeDesembolsar
                    puedeCustodiar = puedeDesembolsar
                    puedeRegistrarArqueo = puedeArqueo
                    puedeGestionarSocios = puedeGestion
                    puedeRegistrarAhorros = puedeAhorro
                    puedeGestionarActividades = puedeActividades
                    actividadesCaja = actividades
                    resumenesActividad = resumenes
                    gruposTurno = grupos
                    configuracionRotacion = configRotacion
                    cargandoActividades = false
                    if (errorActividadesLocal && !procesandoActividad) {
                        mensajeActividad = "No se pudieron cargar las actividades."
                        errorActividad = true
                    }
                    aportesCaja = aportesRecientes
                    totalAportesCaja = totalAportes
                    cargandoAportes = false
                    if (errorAportesLocal && !procesandoAporte) {
                        mensajeAporte = "No se pudo cargar el historial de ahorros."
                        errorAporte = true
                    }
                    puedeRespaldarDatos = puedeRespaldar
                    sociosCaja = miembrosCaja
                    cargosAsignables = cargosPermitidos
                    cargandoSociosCaja = false
                    if (errorSociosLocal && !procesandoSocio) {
                        mensajeGestionSocios = "No se pudo cargar el catálogo de socios."
                        errorGestionSocios = true
                    }
                    arqueosCaja = arqueosRecientes
                    nombresOperadoresArqueo = nombresOperadores
                    cargandoArqueos = false
                    if (errorArqueosLocal && !procesandoArqueo) {
                        mensajeArqueo = "No se pudo cargar el historial de arqueos."
                        errorArqueo = true
                    }
                    solicitudesPendientes = solicitudesPorAprobar
                    nombresSociosPorPrestamo = nombresSocios
                    cargandoSolicitudesPendientes = false
                    errorSolicitudesPendientes = errorSolicitudes
                    expedientesAprobados = prestamosAprobados
                    cargandoExpedientesAprobados = false
                    errorExpedientesAprobados = errorExpedientes
                    prestamosEnPapeleo = prestamosListosParaDesembolso
                    cargandoPrestamosEnPapeleo = false
                    errorPrestamosEnPapeleo = errorDesembolsos
                    prestamosParaCobro = prestamosDesembolsados
                    saldoCustodia = saldoDeCustodia
                    efectivoEnTransito = enTransito
                    transferenciasCustodia = historialCustodia
                    custodiosActivos = custodios
                    tieneSaldoApertura = puedeDesembolsar && aperturaRegistrada
                    nombresCustodios = nombresCustodiosCaja
                    if (errorCustodiaLocal) {
                        mensajeCustodia = "No se pudo consultar el saldo de custodia."
                        errorCustodia = true
                    } else if (!procesandoCustodia) {
                        errorCustodia = false
                    }
                    cargandoPrestamosParaCobro = false
                    errorPrestamosParaCobro = errorPagos
                    if (errorLiquidez) {
                        errores.add("No se pudo actualizar la información de caja.")
                    }
                    errorCaja = errores.takeIf { it.isNotEmpty() }?.joinToString(" ")
                }
            }
        }
    }

    private fun solicitarPrestamo(montoTexto: String, plazoTexto: String) {
        if (cargandoSolicitudPrestamo) return
        val caja = nombreCaja ?: return
        val socioId = socioIdActivo ?: return
        cargandoSolicitudPrestamo = true
        mensajeSolicitudPrestamo = null
        errorSolicitudPrestamo = false
        lifecycleScope.launch {
            val error = try {
                withContext(Dispatchers.IO) {
                    aplicacion.solicitarPrestamoUseCase.ejecutar(
                        socioId,
                        Dinero.de(montoTexto.trim().replace(',', '.')),
                        plazoTexto.trim().toInt(),
                        System.currentTimeMillis(),
                        SystemClock.elapsedRealtime()
                    )
                }
                null
            } catch (exception: RuntimeException) {
                exception
            }
            cargandoSolicitudPrestamo = false
            if (error == null) {
                mensajeSolicitudPrestamo = "Solicitud registrada. Ya aparece en Mis préstamos."
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeSolicitudPrestamo = when (error) {
                    is SecurityException -> "Tu perfil no tiene permiso para solicitar créditos."
                    is IllegalArgumentException ->
                        "Revisa el monto y el plazo ingresados."
                    else -> "No se pudo registrar la solicitud. Intenta de nuevo."
                }
                errorSolicitudPrestamo = true
            }
        }
    }

    private fun limpiarMensajeSolicitudPrestamo() {
        mensajeSolicitudPrestamo = null
        errorSolicitudPrestamo = false
    }

    private fun registrarVotoPrestamo(prestamoId: String, montoTexto: String) {
        if (cargandoVotoPrestamoId != null || !puedeAprobarPrestamos) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        cargandoVotoPrestamoId = prestamoId
        mensajeVotoPrestamo = null
        errorVotoPrestamo = false
        lifecycleScope.launch {
            var resultado: Prestamo? = null
            val error = try {
                resultado = withContext(Dispatchers.IO) {
                    aplicacion.registrarVotoAprobacionUseCase.ejecutar(
                        prestamoId,
                        Dinero.de(montoTexto.trim().replace(',', '.')),
                        SystemClock.elapsedRealtime()
                    )
                }
                null
            } catch (exception: RuntimeException) {
                exception
            }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            cargandoVotoPrestamoId = null
            val prestamoResultado = resultado
            if (error == null && prestamoResultado != null) {
                mensajeVotoPrestamo = if (
                    prestamoResultado.estado == EstadoPrestamo.APROBADO
                ) {
                    "Quórum alcanzado. El préstamo quedó aprobado."
                } else {
                    "Voto registrado. Falta otro miembro distinto del comité."
                }
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeVotoPrestamo = when (error) {
                    is SecurityException -> "No se pudo registrar el voto con este perfil o sesión."
                    is IllegalArgumentException -> "Revisa el monto propuesto para el crédito."
                    else -> "No se pudo registrar el voto. Intenta de nuevo."
                }
                errorVotoPrestamo = true
            }
        }
    }

    private fun pasarPrestamoAPapeleo(prestamoId: String) {
        if (cargandoPapeleoPrestamoId != null || !puedeValidarExpedientes) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        cargandoPapeleoPrestamoId = prestamoId
        mensajePapeleoPrestamo = null
        errorPapeleoPrestamo = false
        lifecycleScope.launch {
            val error = try {
                withContext(Dispatchers.IO) {
                    aplicacion.pasarPrestamoAPapeleoUseCase.ejecutar(
                        prestamoId,
                        SystemClock.elapsedRealtime()
                    )
                }
                null
            } catch (exception: RuntimeException) {
                exception
            }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            cargandoPapeleoPrestamoId = null
            if (error == null) {
                mensajePapeleoPrestamo = "Expediente enviado a papeleo."
                cargarDatosCaja(caja, socioId)
            } else {
                mensajePapeleoPrestamo = when (error) {
                    is SecurityException -> "Tu perfil no tiene permiso para validar expedientes."
                    is IllegalStateException -> "El préstamo ya no está aprobado. Actualiza e intenta de nuevo."
                    else -> "No se pudo actualizar el expediente. Intenta de nuevo."
                }
                errorPapeleoPrestamo = true
            }
        }
    }

    private fun desembolsarPrestamo(prestamoId: String, primerVencimientoMillis: Long) {
        if (cargandoDesembolsoPrestamoId != null || !puedeDesembolsarPrestamos) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        cargandoDesembolsoPrestamoId = prestamoId
        mensajeDesembolsoPrestamo = null
        errorDesembolsoPrestamo = false
        lifecycleScope.launch {
            val error = try {
                withContext(Dispatchers.IO) {
                    aplicacion.desembolsarPrestamoUseCase.ejecutar(
                        prestamoId,
                        primerVencimientoMillis,
                        System.currentTimeMillis(),
                        SystemClock.elapsedRealtime()
                    )
                }
                null
            } catch (exception: RuntimeException) {
                exception
            }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            cargandoDesembolsoPrestamoId = null
            if (error == null) {
                mensajeDesembolsoPrestamo = "Desembolso registrado en caja."
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeDesembolsoPrestamo = when (error) {
                    is SecurityException -> "Tu perfil no tiene permiso para desembolsar créditos."
                    is IllegalStateException -> "El préstamo ya no está listo para desembolsarse."
                    else -> "No se pudo registrar el desembolso. Intenta de nuevo."
                }
                errorDesembolsoPrestamo = true
            }
        }
    }

    private fun registrarPagoPrestamo(prestamoId: String, montoTexto: String, pinTexto: String) {
        if (cargandoPagoPrestamoId != null || !puedeDesembolsarPrestamos) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        cargandoPagoPrestamoId = prestamoId
        mensajePagoPrestamo = null
        errorPagoPrestamo = false
        lifecycleScope.launch {
            var resultado: com.larrysuarez.sirca.domain.finanzas.ResultadoPago? = null
            val error = try {
                withContext(Dispatchers.IO) {
                    val pin = pinTexto.toCharArray()
                    try {
                        resultado = aplicacion.registrarPagoPrestamoUseCase.ejecutar(
                            prestamoId,
                            Dinero.de(montoTexto.trim().replace(',', '.')),
                            pin,
                            System.currentTimeMillis(),
                            SystemClock.elapsedRealtime()
                        )
                    } finally {
                        pin.fill('\u0000')
                    }
                }
                null
            } catch (exception: RuntimeException) {
                exception
            }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            cargandoPagoPrestamoId = null
            val pagoResultado = resultado
            if (error == null && pagoResultado != null) {
                val imputacion = pagoResultado.imputacion
                mensajePagoPrestamo = "Pago registrado: mora L ${imputacion.enMora}, " +
                    "interés L ${imputacion.enInteres}, capital L ${imputacion.enCapital}."
                try {
                    val datosCaja = withContext(Dispatchers.IO) {
                        aplicacion.repositorioDatosCaja.obtener().orElse(null) as? DatosCaja
                    }
                    if (datosCaja != null) {
                        val prestamoActualizado = pagoResultado.prestamo
                        val prestamoOriginal = prestamosParaCobro.firstOrNull { it.id == prestamoId }
                        val socioTitularId = prestamoOriginal?.socioId ?: socioId
                        val socioTitularObj = sociosCaja.firstOrNull { it.id == socioTitularId }
                        val socioNombre = socioTitularObj?.nombre ?: "Socio"
                        val socioDni = socioTitularObj?.dni ?: "0000-0000-00000"
                        val custodioNombre = nombresCustodios[socioId] ?: "Custodio"

                        val recibo = ReciboPago(
                            caja = datosCaja,
                            socio = socioNombre,
                            dniSocio = socioDni,
                            prestamoId = prestamoId,
                            custodio = custodioNombre,
                            fechaMillis = System.currentTimeMillis(),
                            montoRecibido = Dinero.de(montoTexto.trim().replace(',', '.')),
                            aplicadoMora = imputacion.enMora,
                            aplicadoInteres = imputacion.enInteres,
                            aplicadoCapital = imputacion.enCapital,
                            saldoCapital = prestamoActualizado.saldoPendiente
                        )
                        ultimoReciboGenerado = recibo
                        ultimoPdfReciboGenerado = GeneradorReciboPagoPdf.crear(this@MainActivity, recibo)
                    }
                } catch (e: Exception) {
                    // Ignorar si falla
                }
                cargarDatosCaja(caja, socioId)
            } else {
                mensajePagoPrestamo = when (error) {
                    is SecurityException -> "No se pudo validar el PIN o el permiso para cobrar."
                    is IllegalArgumentException -> "El monto no es válido o supera la deuda pendiente."
                    else -> "No se pudo registrar el pago. Intenta de nuevo."
                }
                errorPagoPrestamo = true
            }
        }
    }

    private fun compartirReciboPdf() {
        val archivo = ultimoPdfReciboGenerado ?: return
        GeneradorReciboPagoPdf.compartirPdf(this, archivo)
    }

    private fun compartirReciboWhatsApp() {
        val recibo = ultimoReciboGenerado ?: return
        GeneradorReciboPagoPdf.compartirWhatsApp(this, recibo)
    }

    private fun exportarLibroDiarioCsv() {
        val listaMovimientos = movimientos
        if (listaMovimientos.isEmpty()) return
        val mapaNombres = sociosCaja.associate { it.id to it.nombre }
        val archivoCsv = ExportadorReportes.exportarMovimientosCsv(this, listaMovimientos, mapaNombres)
        ExportadorReportes.compartirArchivo(this, archivoCsv, "text/csv", "Compartir Libro Diario (CSV)")
    }

    private fun exportarReporteActividades(resumenes: List<ResumenActividad>) {
        if (!puedeGestionarActividades || resumenes.isEmpty()) return
        val archivo = ExportadorReportes.exportarActividadesCsv(this, resumenes)
        ExportadorReportes.compartirArchivo(this, archivo, "text/csv", "Compartir Reporte de Actividades")
    }

    private fun exportarRespaldo(destino: Uri, contrasena: CharArray) {
        if (!puedeRespaldarDatos || procesandoRespaldo) {
            contrasena.fill('\u0000')
            return
        }
        procesandoRespaldo = true
        mensajeRespaldo = "Creando copia cifrada…"
        errorRespaldo = false
        lifecycleScope.launch {
            val resultado = try {
                withContext(Dispatchers.IO) {
                    RespaldoDatosManager.exportar(
                        applicationContext,
                        aplicacion.baseDatos,
                        destino,
                        contrasena,
                        crearMetadatosRespaldo()
                    )
                }
                null
            } catch (exception: Exception) {
                contrasena.fill('\u0000')
                exception.message ?: "Error inesperado"
            }
            procesandoRespaldo = false
            if (resultado == null) {
                mensajeRespaldo = "Copia creada. Consérvala junto con su contraseña."
                errorRespaldo = false
            } else {
                mensajeRespaldo = "No se pudo crear la copia: $resultado"
                errorRespaldo = true
            }
        }
    }

    private fun restaurarRespaldo(origen: Uri, contrasena: CharArray) {
        if (procesandoRespaldo || nombreSocio != null) {
            contrasena.fill('\u0000')
            return
        }
        procesandoRespaldo = true
        mensaje = "Validando y restaurando la copia…"
        mensajeEsExito = false
        lifecycleScope.launch {
            val resultado = try {
                withContext(Dispatchers.IO) {
                    RespaldoDatosManager.importar(applicationContext, origen, contrasena)
                }
                null
            } catch (exception: Exception) {
                contrasena.fill('\u0000')
                exception.message ?: "Error inesperado"
            }
            procesandoRespaldo = false
            if (resultado == null) {
                mensaje = "Copia restaurada. Ya puedes iniciar sesión."
                mensajeEsExito = true
            } else {
                mensaje = "No se pudo restaurar la copia: $resultado"
                mensajeEsExito = false
            }
        }
    }

    private fun crearMetadatosRespaldo(): String {
        val caja = nombreCaja ?: throw IllegalStateException("No hay una caja activa")
        val datosCaja = aplicacion.repositorioDatosCaja.obtener()
            .orElseThrow { IllegalStateException("Faltan los datos institucionales de la caja") }
        val credenciales = RepositorioCredencialesPinCifrado(applicationContext)
        val hashes = JSONObject()
        aplicacion.repositorioSocios.listarPorCaja(caja).forEach { socio ->
            val hash = credenciales.obtenerHash(socio.id)
            if (hash != null) hashes.put(socio.id, hash)
        }
        val datos = JSONObject()
            .put("nombre", datosCaja.nombre)
            .put("rtn", datosCaja.rtn)
            .put("ubicacion", datosCaja.ubicacion)
            .put("telefono", datosCaja.telefono)
        return JSONObject()
            .put("version", 1)
            .put("datosCaja", datos)
            .put("hashesPin", hashes)
            .toString()
    }

    private fun generarPagarePdf(prestamoId: String) {
        lifecycleScope.launch {
            val resultado = withContext(Dispatchers.IO) {
                val caja = aplicacion.repositorioDatosCaja.obtener().orElse(null) as? DatosCaja
                val prest = aplicacion.repositorioPrestamos.obtenerPorId(prestamoId).orElse(null)
                if (caja != null && prest != null) Pair(caja, prest) else null
            }
            if (resultado == null) return@launch
            val datosCaja = resultado.first
            val prestamo = resultado.second
            val socioDeudor = sociosCaja.firstOrNull { it.id == prestamo.socioId }
            val deudorNombre = socioDeudor?.nombre ?: "Deudor"
            val deudorDni = socioDeudor?.dni ?: "0000-0000-00000"
            val archivoPagare = ExportadorReportes.generarPdfPagare(
                this@MainActivity,
                datosCaja,
                prestamo,
                deudorNombre,
                deudorDni,
                "Fiador Asignado",
                "0000-0000-00000"
            )
            ExportadorReportes.compartirArchivo(this@MainActivity, archivoPagare, "application/pdf", "Compartir Pagaré Legal")
        }
    }

    private fun iniciarTransferenciaEfectivo(destinatarioId: String, montoTexto: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.iniciar(
                destinatarioId,
                Dinero.de(montoTexto.trim().replace(',', '.')),
                System.currentTimeMillis(),
                SystemClock.elapsedRealtime()
            )
            "Transferencia enviada. El receptor debe confirmar el efectivo."
        }
    }

    private fun registrarSaldoAperturaEfectivo(montoTexto: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.registrarSaldoApertura(
                Dinero.de(montoTexto.trim().replace(',', '.')),
                System.currentTimeMillis(),
                SystemClock.elapsedRealtime()
            )
            "Saldo físico inicial registrado en caja."
        }
    }

    private fun confirmarTransferenciaEfectivo(transferenciaId: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.confirmar(
                transferenciaId, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Recepción confirmada. El saldo ya está en tu custodia."
        }
    }

    private fun cancelarTransferenciaEfectivo(transferenciaId: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.cancelar(
                transferenciaId, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Transferencia cancelada. El saldo volvió a tu custodia."
        }
    }

    private fun registrarAporte(socioId: String, montoTexto: String, tipo: String, observaciones: String) {
        if (!puedeRegistrarAhorros || procesandoAporte) return
        procesandoAporte = true
        mensajeAporte = null
        errorAporte = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) {
                    aplicacion.registrarAporteUseCase.ejecutar(
                        socioId,
                        Dinero.de(montoTexto),
                        tipo,
                        observaciones,
                        System.currentTimeMillis(),
                        SystemClock.elapsedRealtime()
                    )
                }
                null
            } catch (exception: Exception) {
                exception
            }
            procesandoAporte = false
            if (fallo == null) {
                mensajeAporte = "Aporte registrado y sumado a la liquidez de caja."
                errorAporte = false
                val caja = nombreCaja
                val socio = socioIdActivo
                if (caja != null && socio != null) cargarDatosCaja(caja, socio)
            } else {
                mensajeAporte = when (fallo) {
                    is SecurityException -> "El cargo actual no puede registrar este aporte."
                    is IllegalArgumentException -> fallo.message ?: "Revisa el monto ingresado."
                    else -> "No se pudo registrar el aporte. Intenta de nuevo."
                }
                errorAporte = true
            }
        }
    }

    private fun crearActividad(
        nombre: String,
        tipo: ActividadCaja.Tipo,
        descripcion: String,
        fechaMillis: Long,
        grupo: String,
        asignacionGrupo: ActividadCaja.AsignacionGrupo
    ) {
        if (!puedeGestionarActividades || procesandoActividad) return
        val caja = nombreCaja ?: return
        val socioId = socioIdActivo ?: return
        procesandoActividad = true
        mensajeActividad = null
        errorActividad = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) {
                    aplicacion.repositorioActividades.crear(
                        caja, nombre, tipo, descripcion, fechaMillis, grupo, asignacionGrupo,
                        socioId, System.currentTimeMillis()
                    )
                }
                null
            } catch (exception: Exception) {
                exception
            }
            procesandoActividad = false
            if (fallo == null) {
                resumenesActividad = withContext(Dispatchers.IO) {
                    aplicacion.repositorioActividades.listarResumenPorCaja(caja)
                }
                actividadesCaja = resumenesActividad.map { it.actividad }
                mensajeActividad = "Actividad creada."
                errorActividad = false
            } else {
                mensajeActividad = fallo.message ?: "No se pudo crear la actividad."
                errorActividad = true
            }
        }
    }

    private fun crearGrupoTurno(nombre: String, socioIds: List<String>) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Grupo creado.") {
            aplicacion.repositorioGrupos.crear(caja, nombre, socioIds)
        }
    }

    private fun actualizarGrupoTurno(grupoId: String, socioIds: List<String>) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Integrantes del grupo actualizados.") {
            aplicacion.repositorioGrupos.actualizarIntegrantes(caja, grupoId, socioIds)
        }
    }

    private fun moverGrupoTurno(grupoId: String, desplazamiento: Int) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Orden de grupos actualizado.") {
            aplicacion.repositorioGrupos.mover(caja, grupoId, desplazamiento)
        }
    }

    private fun configurarRotacion(mesInicioMillis: Long, activa: Boolean) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo(if (activa) "Rotación automática activada." else "Rotación automática pausada.") {
            aplicacion.repositorioGrupos.configurarRotacion(caja, mesInicioMillis, activa)
        }
    }

    private fun ejecutarCambioGrupo(mensajeExito: String, accion: () -> Unit) {
        if (!puedeGestionarActividades || procesandoActividad) return
        val caja = nombreCaja ?: return
        procesandoActividad = true
        mensajeActividad = null
        errorActividad = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: Exception) { exception }
            procesandoActividad = false
            if (fallo == null) {
                val resultado = withContext(Dispatchers.IO) {
                    aplicacion.repositorioGrupos.listar(caja) to
                        aplicacion.repositorioGrupos.obtenerConfiguracion(caja)
                }
                gruposTurno = resultado.first
                configuracionRotacion = resultado.second
                mensajeActividad = mensajeExito
                errorActividad = false
            } else {
                mensajeActividad = fallo.message ?: "No se pudo actualizar el turno de grupos."
                errorActividad = true
            }
        }
    }

    private fun seleccionarActividad(actividadId: String) {
        if (!puedeGestionarActividades) return
        actividadDetalleId = actividadId
        cargosActividad = emptyList()
        pagosActividad = emptyList()
        gastosActividad = emptyList()
        cargarDetalleActividad(actividadId)
    }

    private fun cargarDetalleActividad(actividadId: String) {
        cargandoDetalleActividad = true
        lifecycleScope.launch {
            try {
                val detalle = withContext(Dispatchers.IO) {
                    Triple(
                        aplicacion.repositorioActividades.listarCargos(actividadId),
                        aplicacion.repositorioActividades.listarPagos(actividadId),
                        aplicacion.repositorioActividades.listarGastos(actividadId)
                    )
                }
                if (actividadDetalleId == actividadId) {
                    cargosActividad = detalle.first
                    pagosActividad = detalle.second
                    gastosActividad = detalle.third
                }
            } catch (exception: Exception) {
                mensajeActividad = "No se pudo cargar el detalle de la actividad."
                errorActividad = true
            } finally {
                cargandoDetalleActividad = false
            }
        }
    }

    private fun registrarCargoActividad(
        actividadId: String,
        socioId: String,
        concepto: String,
        cantidad: Int,
        precioUnitario: String
    ) {
        ejecutarOperacionActividad(actividadId, "Cargo registrado.") {
            aplicacion.repositorioActividades.registrarCargo(
                actividadId, socioId, concepto, cantidad, precioUnitario,
                socioIdActivo ?: throw IllegalStateException("La sesión no está disponible"),
                System.currentTimeMillis()
            )
        }
    }

    private fun registrarPagoActividad(
        actividadId: String,
        socioId: String,
        monto: String,
        observacion: String
    ) {
        ejecutarOperacionActividad(actividadId, "Pago registrado.") {
            aplicacion.repositorioActividades.registrarPago(
                actividadId, socioId, monto, observacion,
                socioIdActivo ?: throw IllegalStateException("La sesión no está disponible"),
                System.currentTimeMillis()
            )
        }
    }

    private fun registrarGastoActividad(
        actividadId: String,
        concepto: String,
        monto: String,
        pagadoPor: String,
        fechaMillis: Long
    ) {
        ejecutarOperacionActividad(actividadId, "Gasto registrado.") {
            aplicacion.repositorioActividades.registrarGasto(
                actividadId, concepto, monto, pagadoPor,
                socioIdActivo ?: throw IllegalStateException("La sesión no está disponible"),
                fechaMillis
            )
        }
    }

    private fun ejecutarOperacionActividad(
        actividadId: String,
        mensajeExito: String,
        accion: () -> Unit
    ) {
        if (!puedeGestionarActividades || procesandoActividad) return
        procesandoActividad = true
        mensajeActividad = null
        errorActividad = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: Exception) {
                exception
            }
            procesandoActividad = false
            if (fallo == null) {
                mensajeActividad = mensajeExito
                cargarDetalleActividad(actividadId)
                nombreCaja?.let { caja ->
                    resumenesActividad = withContext(Dispatchers.IO) {
                        aplicacion.repositorioActividades.listarResumenPorCaja(caja)
                    }
                    actividadesCaja = resumenesActividad.map { it.actividad }
                }
            } else {
                mensajeActividad = fallo.message ?: "No se pudo guardar el movimiento de la actividad."
                errorActividad = true
            }
        }
    }

    private fun realizarArqueo(montoTexto: String, observaciones: String) {
        if (procesandoArqueo || !puedeRegistrarArqueo) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        procesandoArqueo = true
        mensajeArqueo = null
        errorArqueo = false
        lifecycleScope.launch {
            var resultado: ArqueoCaja? = null
            val error = try {
                resultado = withContext(Dispatchers.IO) {
                    aplicacion.realizarArqueoCajaUseCase.ejecutar(
                        Dinero.de(montoTexto.trim().replace(',', '.')),
                        observaciones,
                        System.currentTimeMillis(),
                        SystemClock.elapsedRealtime()
                    )
                }
                null
            } catch (exception: RuntimeException) { exception }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            procesandoArqueo = false
            if (error == null && resultado != null) {
                val arqueo = resultado!!
                mensajeArqueo = if (arqueo.diferencia.equals(Dinero.de("0.00"))) {
                    "Arqueo conciliado con el saldo digital."
                } else {
                    "Arqueo registrado con diferencia de L ${arqueo.diferencia}."
                }
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeArqueo = when (error) {
                    is SecurityException -> "Tu perfil no tiene permiso para registrar arqueos."
                    is IllegalArgumentException -> error.message ?: "Revisa el efectivo contado y las observaciones."
                    else -> "No se pudo guardar el arqueo."
                }
                errorArqueo = true
            }
        }
    }

    private fun registrarSocio(
        dni: String, nombre: String, telefono: String, cargo: Cargo, pin: CharArray
    ) {
        if (procesandoSocio || !puedeGestionarSocios) {
            pin.fill('\u0000')
            return
        }
        ejecutarGestionSocios {
            try {
                aplicacion.gestionarSociosUseCase.registrar(
                    dni, nombre, telefono, cargo, pin,
                    System.currentTimeMillis(), SystemClock.elapsedRealtime()
                )
            } finally {
                pin.fill('\u0000')
            }
            "Socio registrado. Entrégale su documento, caja y PIN inicial de forma segura."
        }
    }

    private fun cambiarCargoSocio(socioId: String, cargo: Cargo) {
        ejecutarGestionSocios {
            aplicacion.gestionarSociosUseCase.cambiarCargo(
                socioId, cargo, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Cargo actualizado."
        }
    }

    private fun cambiarEstadoSocio(socioId: String, activo: Boolean) {
        ejecutarGestionSocios {
            aplicacion.gestionarSociosUseCase.cambiarEstado(
                socioId, activo, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            if (activo) "Acceso reactivado." else "Socio desactivado."
        }
    }

    private fun ejecutarGestionSocios(accion: () -> String) {
        if (procesandoSocio || !puedeGestionarSocios) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        procesandoSocio = true
        mensajeGestionSocios = null
        errorGestionSocios = false
        lifecycleScope.launch {
            var mensajeAccion: String? = null
            val error = try {
                mensajeAccion = withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: RuntimeException) { exception }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            procesandoSocio = false
            if (error == null) {
                mensajeGestionSocios = mensajeAccion
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeGestionSocios = when (error) {
                    is SecurityException -> error.message ?: "No tienes permiso para esa operación."
                    is IllegalArgumentException -> error.message ?: "Revisa los datos ingresados."
                    is IllegalStateException -> error.message ?: "No se pudo actualizar el socio."
                    else -> "No se pudo completar la operación con el socio."
                }
                errorGestionSocios = true
            }
        }
    }

    private fun ejecutarAccionCustodia(accion: () -> String) {
        if (procesandoCustodia || !puedeCustodiar) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        procesandoCustodia = true
        mensajeCustodia = null
        errorCustodia = false
        lifecycleScope.launch {
            var respuesta: String? = null
            val error = try {
                respuesta = withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: RuntimeException) { exception }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            procesandoCustodia = false
            if (error == null) {
                mensajeCustodia = respuesta
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeCustodia = when (error) {
                    is SecurityException -> "La sesión o el cargo ya no permiten esta operación."
                    is IllegalArgumentException -> "Ingresa un monto válido y un custodio de la misma caja."
                    is IllegalStateException -> error.message ?: "No se pudo completar la operación."
                    else -> "No se pudo completar la operación de custodia."
                }
                errorCustodia = true
            }
        }
    }

    private fun cerrarObservacionLiquidez() {
        val suscripcion = suscripcionLiquidez ?: return
        suscripcionLiquidez = null
        try {
            suscripcion.close()
        } catch (error: Exception) {
            errorCaja = "No se pudo cerrar la actualización de caja."
        }
    }
}
