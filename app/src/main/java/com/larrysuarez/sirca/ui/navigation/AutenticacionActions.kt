package com.larrysuarez.sirca.ui.navigation

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.security.AutenticarSocioUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.edit

internal fun MainActivity.iniciarSesion(dni: String, caja: String, pin: CharArray) {
    if (cargando) {
        pin.fill('\u0000')
        return
    }
    cargando = true
    mensaje = null
    mensajeEsExito = false
    lifecycleScope.launch {
        val resultado = ejecutarAutenticacion(dni, caja, pin)
        cargando = false
        if (resultado == null) {
            mensaje = "No se pudo completar el acceso. Intenta de nuevo."
        } else {
            procesarResultadoAutenticacion(dni.trim(), resultado)
        }
    }
}

private suspend fun MainActivity.ejecutarAutenticacion(
    dni: String,
    caja: String,
    pin: CharArray
): AutenticarSocioUseCase.Resultado? = try {
    withContext(Dispatchers.IO) {
        aplicacion.autenticarSocioUseCase.ejecutar(
            dni,
            caja,
            pin,
            System.currentTimeMillis(),
            SystemClock.elapsedRealtime()
        )
    }
} catch (_: RuntimeException) {
    pin.fill('\u0000')
    null
}

private fun MainActivity.procesarResultadoAutenticacion(
    dni: String,
    resultado: AutenticarSocioUseCase.Resultado
) {
    when (resultado.tipo) {
        AutenticarSocioUseCase.TipoResultado.AUTENTICADO -> {
            getSharedPreferences("sirca_ultimo_acceso", android.content.Context.MODE_PRIVATE)
                .edit {
                    putString("ultimo_dni", dni)
                        .putString("ultima_caja", resultado.nombreCaja)
                }
            nombreSocio = resultado.nombreSocio
            nombreCaja = resultado.nombreCaja
            val socioId = aplicacion.gestorSesion
                .obtenerSesionActiva(SystemClock.elapsedRealtime())
                .orElseThrow { IllegalStateException("La sesión no está disponible") }
                .socioId
            socioIdActivo = socioId
            observarCajaActiva(resultado.nombreCaja, socioId)
            vigilarVencimientoSesion()
        }
        AutenticarSocioUseCase.TipoResultado.BLOQUEADO -> {
            val segundos = (resultado.esperaRestanteMillis + 999L) / 1000L
            mensaje = "Demasiados intentos. Intenta de nuevo en $segundos s."
        }
        AutenticarSocioUseCase.TipoResultado.CREDENCIALES_INVALIDAS -> {
            mensaje = "No se pudo iniciar sesión. Revisa el documento, la caja y el PIN."
        }
    }
}
