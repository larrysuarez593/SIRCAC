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

internal fun MainActivity.crearMetadatosRespaldo(): String {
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

internal fun MainActivity.generarPagarePdf(prestamoId: String) {
        val activity = this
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
                activity,
                datosCaja,
                prestamo,
                deudorNombre,
                deudorDni,
                "Fiador Asignado",
                "0000-0000-00000"
            )
            ExportadorReportes.compartirArchivo(activity, archivoPagare, "application/pdf", "Compartir Pagaré Legal")
        }
    }

internal fun MainActivity.iniciarTransferenciaEfectivo(destinatarioId: String, montoTexto: String) {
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

internal fun MainActivity.registrarSaldoAperturaEfectivo(montoTexto: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.registrarSaldoApertura(
                Dinero.de(montoTexto.trim().replace(',', '.')),
                System.currentTimeMillis(),
                SystemClock.elapsedRealtime()
            )
            "Saldo físico inicial registrado en caja."
        }
    }

internal fun MainActivity.confirmarTransferenciaEfectivo(transferenciaId: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.confirmar(
                transferenciaId, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Recepción confirmada. El saldo ya está en tu custodia."
        }
    }

internal fun MainActivity.cancelarTransferenciaEfectivo(transferenciaId: String) {
        ejecutarAccionCustodia {
            aplicacion.gestionarCustodiaEfectivoUseCase.cancelar(
                transferenciaId, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Transferencia cancelada. El saldo volvió a tu custodia."
        }
    }

internal fun MainActivity.registrarAporte(socioId: String, montoTexto: String, tipo: String, observaciones: String) {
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

internal fun MainActivity.crearActividad(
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

