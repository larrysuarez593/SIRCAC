package com.larrysuarez.sirca.caja.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.cargarDatosCaja

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.comun.util.Dinero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        } catch (_: Exception) {
            errorCaja = "No se pudo cerrar la actualización de caja."
        }

}
