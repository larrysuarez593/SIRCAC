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

internal fun MainActivity.solicitarPrestamo(montoTexto: String, plazoTexto: String) {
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

internal fun MainActivity.limpiarMensajeSolicitudPrestamo() {
        mensajeSolicitudPrestamo = null
        errorSolicitudPrestamo = false
    }

internal fun MainActivity.registrarVotoPrestamo(prestamoId: String, montoTexto: String) {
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

internal fun MainActivity.pasarPrestamoAPapeleo(prestamoId: String) {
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

internal fun MainActivity.desembolsarPrestamo(prestamoId: String, primerVencimientoMillis: Long) {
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

