package com.larrysuarez.sirca.prestamos.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.cargarDatosCaja

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.prestamos.reglas.ResultadoPago
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja
import com.larrysuarez.sirca.reportes.exportacion.GeneradorReciboPagoPdf
import com.larrysuarez.sirca.reportes.exportacion.ReciboPago
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.registrarPagoPrestamo(prestamoId: String, montoTexto: String, pinTexto: String) {
    if (cargandoPagoPrestamoId != null || !puedeDesembolsarPrestamos) return
    val socioId = socioIdActivo ?: return
    val caja = nombreCaja ?: return
    cargandoPagoPrestamoId = prestamoId
    mensajePagoPrestamo = null
    errorPagoPrestamo = false
    lifecycleScope.launch {
        var resultado: ResultadoPago? = null
        val error = try {
            withContext(Dispatchers.IO) {
                resultado = ejecutarTransaccionPago(prestamoId, montoTexto, pinTexto)
            }
            null
        } catch (exception: RuntimeException) {
            exception
        }
        if (socioIdActivo != socioId || nombreCaja != caja) return@launch
        cargandoPagoPrestamoId = null
        procesarResultadoPago(resultado, error, prestamoId, montoTexto, socioId, caja)
    }
}

private fun MainActivity.ejecutarTransaccionPago(
    prestamoId: String,
    montoTexto: String,
    pinTexto: String
): ResultadoPago {
    val pin = pinTexto.toCharArray()
    return try {
        aplicacion.registrarPagoPrestamoUseCase.ejecutar(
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

private suspend fun MainActivity.procesarResultadoPago(
    pagoResultado: ResultadoPago?,
    error: Exception?,
    prestamoId: String,
    montoTexto: String,
    socioId: String,
    caja: String
) {
    if (error == null && pagoResultado != null) {
        val imputacion = pagoResultado.imputacion
        mensajePagoPrestamo = "Pago registrado: mora L ${imputacion.enMora}, " +
            "interés L ${imputacion.enInteres}, capital L ${imputacion.enCapital}."
        intentarGenerarRecibo(pagoResultado, prestamoId, montoTexto, socioId)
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

private suspend fun MainActivity.intentarGenerarRecibo(
    pagoResultado: ResultadoPago,
    prestamoId: String,
    montoTexto: String,
    socioId: String
) {
    try {
        val datosCaja = withContext(Dispatchers.IO) {
            aplicacion.repositorioDatosCaja.obtener().orElse(null)
        } ?: return
        val recibo = construirReciboPago(pagoResultado, prestamoId, montoTexto, socioId, datosCaja)
        ultimoReciboGenerado = recibo
        ultimoPdfReciboGenerado = GeneradorReciboPagoPdf.crear(this, recibo)
    } catch (_: Exception) {
        mensajePagoPrestamo = "El pago quedó registrado, pero no se pudo generar el recibo."
    }
}

private fun MainActivity.construirReciboPago(
    pagoResultado: ResultadoPago,
    prestamoId: String,
    montoTexto: String,
    socioId: String,
    datosCaja: DatosCaja
): ReciboPago {
    val prestamoActualizado = pagoResultado.prestamo
    val prestamoOriginal = prestamosParaCobro.firstOrNull { it.id == prestamoId }
    val socioTitularId = prestamoOriginal?.socioId ?: socioId
    val socioTitularObj = sociosCaja.firstOrNull { it.id == socioTitularId }
    val titular = checkNotNull(socioTitularObj) { "No se encontró el titular del préstamo" }
    val socioNombre = titular.nombre
    val socioDni = titular.dni
    val custodioNombre = nombresCustodios[socioId] ?: "Custodio"
    val imputacion = pagoResultado.imputacion

    return ReciboPago(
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
}
