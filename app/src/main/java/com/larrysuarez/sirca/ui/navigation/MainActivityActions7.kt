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

internal fun MainActivity.crearGrupoTurno(nombre: String, socioIds: List<String>) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Grupo creado.") {
            aplicacion.repositorioGrupos.crear(caja, nombre, socioIds)
        }
    }

internal fun MainActivity.actualizarGrupoTurno(grupoId: String, socioIds: List<String>) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Integrantes del grupo actualizados.") {
            aplicacion.repositorioGrupos.actualizarIntegrantes(caja, grupoId, socioIds)
        }
    }

internal fun MainActivity.moverGrupoTurno(grupoId: String, desplazamiento: Int) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Orden de grupos actualizado.") {
            aplicacion.repositorioGrupos.mover(caja, grupoId, desplazamiento)
        }
    }

internal fun MainActivity.configurarRotacion(mesInicioMillis: Long, activa: Boolean) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo(if (activa) "Rotación automática activada." else "Rotación automática pausada.") {
            aplicacion.repositorioGrupos.configurarRotacion(caja, mesInicioMillis, activa)
        }
    }

internal fun MainActivity.ejecutarCambioGrupo(mensajeExito: String, accion: () -> Unit) {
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

internal fun MainActivity.seleccionarActividad(actividadId: String) {
        if (!puedeGestionarActividades) return
        actividadDetalleId = actividadId
        cargosActividad = emptyList()
        pagosActividad = emptyList()
        gastosActividad = emptyList()
        cargarDetalleActividad(actividadId)
    }

internal fun MainActivity.cargarDetalleActividad(actividadId: String) {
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

internal fun MainActivity.registrarCargoActividad(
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

internal fun MainActivity.registrarPagoActividad(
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

internal fun MainActivity.registrarGastoActividad(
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

internal fun MainActivity.ejecutarOperacionActividad(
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

