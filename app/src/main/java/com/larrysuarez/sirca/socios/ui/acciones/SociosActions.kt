package com.larrysuarez.sirca.socios.ui.acciones

import com.larrysuarez.sirca.navegacion.MainActivity
import com.larrysuarez.sirca.navegacion.cargarDatosCaja
import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.acceso.seguridad.Cargo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.registrarSocio(
        dni: String, nombre: String, telefono: String, cargo: Cargo, pin: CharArray
    ) {
        if (procesandoSocio || !puedeGestionarSocios) {
            pin.fill('\u0000')
            return
        }
        ejecutarGestionSocios {
            try {
                aplicacion.gestionarSociosUseCase.registrar(
                    dni, nombre, telefono, cargo, pin,
                    System.currentTimeMillis(), SystemClock.elapsedRealtime()
                )
            } finally {
                pin.fill('\u0000')
            }
            "Socio registrado. Entrégale su documento, caja y PIN inicial de forma segura."
        }
    }

internal fun MainActivity.cambiarCargoSocio(socioId: String, cargo: Cargo) {
        ejecutarGestionSocios {
            aplicacion.gestionarSociosUseCase.cambiarCargo(
                socioId, cargo, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            "Cargo actualizado."
        }
    }

internal fun MainActivity.cambiarEstadoSocio(socioId: String, activo: Boolean) {
        ejecutarGestionSocios {
            aplicacion.gestionarSociosUseCase.cambiarEstado(
                socioId, activo, System.currentTimeMillis(), SystemClock.elapsedRealtime()
            )
            if (activo) "Acceso reactivado." else "Socio desactivado."
        }
    }

internal fun MainActivity.ejecutarGestionSocios(accion: () -> String) {
        if (procesandoSocio || !puedeGestionarSocios) return
        val socioId = socioIdActivo ?: return
        val caja = nombreCaja ?: return
        procesandoSocio = true
        mensajeGestionSocios = null
        errorGestionSocios = false
        lifecycleScope.launch {
            var mensajeAccion: String? = null
            val error = try {
                mensajeAccion = withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: RuntimeException) { exception }
            if (socioIdActivo != socioId || nombreCaja != caja) return@launch
            procesandoSocio = false
            if (error == null) {
                mensajeGestionSocios = mensajeAccion
                cargarDatosCaja(caja, socioId)
            } else {
                mensajeGestionSocios = when (error) {
                    is SecurityException -> error.message ?: "No tienes permiso para esa operación."
                    is IllegalArgumentException -> error.message ?: "Revisa los datos ingresados."
                    is IllegalStateException -> error.message ?: "No se pudo actualizar el socio."
                    else -> "No se pudo completar la operación con el socio."
                }
                errorGestionSocios = true
            }
        }
    }
