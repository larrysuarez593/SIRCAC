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

internal fun MainActivity.iniciarSesion(dni: String, caja: String, pin: CharArray) {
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

internal fun MainActivity.cerrarSesion() {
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

