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

internal fun MainActivity.realizarArqueo(montoTexto: String, observaciones: String) {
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

internal fun MainActivity.registrarSocio(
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

internal fun MainActivity.cambiarCargoSocio(socioId: String, cargo: Cargo) {
        ejecutarGestionSocios {
            aplicacion.gestionarSociosUseCase.cambiarCargo(
                socioId, cargo, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Cargo actualizado."
        }
    }

internal fun MainActivity.cambiarEstadoSocio(socioId: String, activo: Boolean) {
        ejecutarGestionSocios {
            aplicacion.gestionarSociosUseCase.cambiarEstado(
                socioId, activo, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            if (activo) "Acceso reactivado." else "Socio desactivado."
        }
    }

internal fun MainActivity.ejecutarGestionSocios(accion: () -> String) {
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

internal fun MainActivity.ejecutarAccionCustodia(accion: () -> String) {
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

internal fun MainActivity.cerrarObservacionLiquidez() {
        val suscripcion = suscripcionLiquidez ?: return
        suscripcionLiquidez = null
        try {
            suscripcion.close()
        } catch (error: Exception) {
            errorCaja = "No se pudo cerrar la actualización de caja."
        }

}
