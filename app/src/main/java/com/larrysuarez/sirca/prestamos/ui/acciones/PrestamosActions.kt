package com.larrysuarez.sirca.prestamos.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.cargarDatosCaja

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.solicitarPrestamo(montoTexto: String, plazoTexto: String) {
    if (cargandoSolicitudPrestamo) return
    val caja = nombreCaja ?: return
    val socioId = socioIdActivo ?: return
    cargandoSolicitudPrestamo = true
    mensajeSolicitudPrestamo = null
    errorSolicitudPrestamo = false
    lifecycleScope.launch {
        val error = ejecutarSolicitudPrestamo(socioId, montoTexto, plazoTexto)
        cargandoSolicitudPrestamo = false
        procesarResultadoSolicitud(error, caja, socioId)
    }
}

private suspend fun MainActivity.ejecutarSolicitudPrestamo(
    socioId: String,
    montoTexto: String,
    plazoTexto: String
): RuntimeException? = try {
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

private fun MainActivity.procesarResultadoSolicitud(
    error: RuntimeException?,
    caja: String,
    socioId: String
) {
    if (error == null) {
        mensajeSolicitudPrestamo = "Solicitud registrada. Ya aparece en Mis préstamos."
        cargarDatosCaja(caja, socioId)
    } else {
        mensajeSolicitudPrestamo = when (error) {
            is SecurityException -> "Tu perfil no tiene permiso para solicitar créditos."
            is IllegalArgumentException -> "Revisa el monto y el plazo ingresados."
            else -> "No se pudo registrar la solicitud. Intenta de nuevo."
        }
        errorSolicitudPrestamo = true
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
            withContext(Dispatchers.IO) {
                resultado = aplicacion.registrarVotoAprobacionUseCase.ejecutar(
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
        procesarResultadoVoto(resultado, error, caja, socioId)
    }
}

private fun MainActivity.procesarResultadoVoto(
    prestamoResultado: Prestamo?,
    error: RuntimeException?,
    caja: String,
    socioId: String
) {
    if (error == null && prestamoResultado != null) {
        mensajeVotoPrestamo = if (prestamoResultado.estado == EstadoPrestamo.APROBADO) {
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

internal fun MainActivity.pasarPrestamoAPapeleo(prestamoId: String) {
    if (cargandoPapeleoPrestamoId != null || !puedeValidarExpedientes) return
    val socioId = socioIdActivo ?: return
    val caja = nombreCaja ?: return
    cargandoPapeleoPrestamoId = prestamoId
    mensajePapeleoPrestamo = null
    errorPapeleoPrestamo = false
    lifecycleScope.launch {
        val error = ejecutarPasarAPapeleo(prestamoId)
        if (socioIdActivo != socioId || nombreCaja != caja) return@launch
        cargandoPapeleoPrestamoId = null
        procesarResultadoPapeleo(error, caja, socioId)
    }
}

private suspend fun MainActivity.ejecutarPasarAPapeleo(prestamoId: String): RuntimeException? = try {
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

private fun MainActivity.procesarResultadoPapeleo(
    error: RuntimeException?,
    caja: String,
    socioId: String
) {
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

internal fun MainActivity.desembolsarPrestamo(prestamoId: String, primerVencimientoMillis: Long) {
    if (cargandoDesembolsoPrestamoId != null || !puedeDesembolsarPrestamos) return
    val socioId = socioIdActivo ?: return
    val caja = nombreCaja ?: return
    cargandoDesembolsoPrestamoId = prestamoId
    mensajeDesembolsoPrestamo = null
    errorDesembolsoPrestamo = false
    lifecycleScope.launch {
        val error = ejecutarDesembolso(prestamoId, primerVencimientoMillis)
        if (socioIdActivo != socioId || nombreCaja != caja) return@launch
        cargandoDesembolsoPrestamoId = null
        procesarResultadoDesembolso(error, caja, socioId)
    }
}

private suspend fun MainActivity.ejecutarDesembolso(
    prestamoId: String,
    primerVencimientoMillis: Long
): RuntimeException? = try {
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

private fun MainActivity.procesarResultadoDesembolso(
    error: RuntimeException?,
    caja: String,
    socioId: String
) {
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
