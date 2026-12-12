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

internal fun MainActivity.registrarCajaInicial(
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

internal fun MainActivity.vigilarVencimientoSesion() {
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

internal fun MainActivity.observarCajaActiva(caja: String, socioId: String) {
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

