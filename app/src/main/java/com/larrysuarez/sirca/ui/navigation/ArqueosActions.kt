package com.larrysuarez.sirca.ui.navigation

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.model.ArqueoCaja
import com.larrysuarez.sirca.core.util.Dinero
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
