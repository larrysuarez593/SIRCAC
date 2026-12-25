package com.larrysuarez.sirca.acceso.ui.acciones

import android.os.SystemClock
import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.observarCajaActiva
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.acceso.seguridad.AlmacenUltimoAccesoCifrado
import com.larrysuarez.sirca.domain.acceso.seguridad.AutenticarSocioUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.ingresarSupabase(correo: String, contrasena: String) {
    if (cargando) return
    cargando = true
    mensaje = null
    lifecycleScope.launch {
        val correcto = try {
            withContext(Dispatchers.IO) { authSupabase.ingresar(correo, contrasena) }
            true
        } catch (_: Exception) { false }
        cargando = false
        accesoRemoto = correcto
        if (!correcto) mensaje = "No se pudo validar el acceso. Revisa tus credenciales y conexión."
    }
}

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
            if (!authSupabase.activa()) {
            accesoRemoto = false
            authSupabase.cerrar()
        }
        mensaje = "No se pudo validar el acceso a esta caja. Revisa los permisos y la conexión."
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
        if (!authSupabase.autoriza(dni, caja)) {
            pin.fill('\u0000')
            throw IllegalStateException("Acceso no autorizado")
        }
        aplicacion.autenticarSocioUseCase.ejecutar(
            dni,
            caja,
            pin,
            System.currentTimeMillis(),
            SystemClock.elapsedRealtime()
        )
    }
} catch (_: Exception) {
    pin.fill('\u0000')
    null
}

private fun MainActivity.procesarResultadoAutenticacion(
    dni: String,
    resultado: AutenticarSocioUseCase.Resultado
) {
    when (resultado.tipo) {
        AutenticarSocioUseCase.TipoResultado.AUTENTICADO -> {
            AlmacenUltimoAccesoCifrado(this).guardar(dni, resultado.nombreCaja)
            nombreSocio = resultado.nombreSocio
            nombreCaja = resultado.nombreCaja
            val socioId = aplicacion.gestorSesion
                .obtenerSesionActiva(SystemClock.elapsedRealtime())
                .orElseThrow { IllegalStateException("La sesión no está disponible") }
                .socioId
            dniActivo = dni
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
