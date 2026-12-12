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

internal fun MainActivity.registrarPagoPrestamo(prestamoId: String, montoTexto: String, pinTexto: String) {
        if (cargandoPagoPrestamoId != null || !puedeDesembolsarPrestamos) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        cargandoPagoPrestamoId = prestamoId
        mensajePagoPrestamo = null
        errorPagoPrestamo = false
        val activity = this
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
                        ultimoPdfReciboGenerado = GeneradorReciboPagoPdf.crear(activity, recibo)
                    }
                } catch (exception: Exception) {
                    mensajePagoPrestamo = "El pago quedó registrado, pero no se pudo generar el recibo."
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

internal fun MainActivity.compartirReciboPdf() {
        val archivo = ultimoPdfReciboGenerado ?: return
        GeneradorReciboPagoPdf.compartirPdf(this, archivo)
    }

internal fun MainActivity.compartirReciboWhatsApp() {
        val recibo = ultimoReciboGenerado ?: return
        GeneradorReciboPagoPdf.compartirWhatsApp(this, recibo)
    }

internal fun MainActivity.exportarLibroDiarioCsv() {
        val listaMovimientos = movimientos
        if (listaMovimientos.isEmpty()) return
        val mapaNombres = sociosCaja.associate { it.id to it.nombre }
        val archivoCsv = ExportadorCsv.exportarMovimientos(this, listaMovimientos, mapaNombres)
        ExportadorReportes.compartirArchivo(this, archivoCsv, "text/csv", "Compartir Libro Diario (CSV)")
    }

internal fun MainActivity.exportarReporteActividades(resumenes: List<ResumenActividad>) {
        if (!puedeGestionarActividades || resumenes.isEmpty()) return
        val archivo = ExportadorCsv.exportarActividades(this, resumenes)
        ExportadorReportes.compartirArchivo(this, archivo, "text/csv", "Compartir Reporte de Actividades")
    }

internal fun MainActivity.exportarRespaldo(destino: Uri, contrasena: CharArray) {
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

internal fun MainActivity.restaurarRespaldo(origen: Uri, contrasena: CharArray) {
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

