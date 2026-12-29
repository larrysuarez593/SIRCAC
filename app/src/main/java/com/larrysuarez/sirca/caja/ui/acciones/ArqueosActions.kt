package com.larrysuarez.sirca.caja.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.cargarDatosCaja

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.caja.modelo.ArqueoCaja
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            withContext(Dispatchers.IO) {
                resultado = aplicacion.realizarArqueoCajaUseCase.ejecutar(
                    Dinero.de(montoTexto.trim().replace(',', '.')),
                    observaciones,
                    System.currentTimeMillis(),
                    SystemClock.elapsedRealtime()
                )
            }
            null
        } catch (exception: RuntimeException) {
            exception
        }
        if (socioIdActivo != socioId || nombreCaja != caja) return@launch
        procesandoArqueo = false
        procesarResultadoArqueo(resultado, error, caja, socioId)
    }
}

private fun MainActivity.procesarResultadoArqueo(
    resultado: ArqueoCaja?,
    error: RuntimeException?,
    caja: String,
    socioId: String
) {
    if (error == null && resultado != null) {
        mensajeArqueo = if (resultado.diferencia.equals(Dinero.de("0.00"))) {
            "Arqueo conciliado con el saldo digital."
        } else {
            "Arqueo registrado con diferencia de L ${resultado.diferencia}."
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
