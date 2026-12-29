package com.larrysuarez.sirca.caja.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity

import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.registrarCajaInicial(
        datos: DatosCaja,
        dni: String,
        nombrePresidente: String,
        telefonoPresidente: String,
        pin: CharArray
    ) {
        if (cargando) {
            pin.fill('\u0000')
            return
        }
        cargando = true
        mensaje = null
        mensajeEsExito = false
        lifecycleScope.launch {
            val error = try {
                withContext(Dispatchers.IO) {
                    check(authSupabase.autoriza(dni, datos.nombre)) {
                        "La cuenta remota no tiene permiso para registrar esta caja."
                    }
                    aplicacion.registrarCajaInicialUseCase.ejecutar(
                        datos,
                        dni,
                        nombrePresidente,
                        telefonoPresidente,
                        pin,
                        System.currentTimeMillis()
                    )
                }
                null
            } catch (exception: Exception) {
                pin.fill('\u0000')
                exception
            }
            cargando = false
            if (error == null) {
                modoRegistro = false
                mensaje = "Caja creada. Ingresa con el documento, nombre de caja y PIN registrados."
                mensajeEsExito = true
            } else {
                mensaje = error.message ?: "No se pudo completar el registro inicial."
            }
        }
    }
