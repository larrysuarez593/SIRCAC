package com.larrysuarez.sirca.ui.navigation

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.model.Aporte
import com.larrysuarez.sirca.core.util.Dinero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
