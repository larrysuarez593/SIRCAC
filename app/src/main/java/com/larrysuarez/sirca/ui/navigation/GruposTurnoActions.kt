package com.larrysuarez.sirca.ui.navigation

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.crearGrupoTurno(nombre: String, socioIds: List<String>) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Grupo creado.") {
            aplicacion.repositorioGrupos.crear(caja, nombre, socioIds)
        }
    }

internal fun MainActivity.actualizarGrupoTurno(grupoId: String, socioIds: List<String>) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Integrantes del grupo actualizados.") {
            aplicacion.repositorioGrupos.actualizarIntegrantes(caja, grupoId, socioIds)
        }
    }

internal fun MainActivity.moverGrupoTurno(grupoId: String, desplazamiento: Int) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo("Orden de grupos actualizado.") {
            aplicacion.repositorioGrupos.mover(caja, grupoId, desplazamiento)
        }
    }

internal fun MainActivity.configurarRotacion(mesInicioMillis: Long, activa: Boolean) {
        val caja = nombreCaja ?: return
        ejecutarCambioGrupo(if (activa) "Rotación automática activada." else "Rotación automática pausada.") {
            aplicacion.repositorioGrupos.configurarRotacion(caja, mesInicioMillis, activa)
        }
    }

internal fun MainActivity.ejecutarCambioGrupo(mensajeExito: String, accion: () -> Unit) {
        if (!puedeGestionarActividades || procesandoActividad) return
        val caja = nombreCaja ?: return
        procesandoActividad = true
        mensajeActividad = null
        errorActividad = false
        lifecycleScope.launch {
            val fallo = try {
                withContext(Dispatchers.IO) { accion() }
                null
            } catch (exception: Exception) { exception }
            procesandoActividad = false
            if (fallo == null) {
                val resultado = withContext(Dispatchers.IO) {
                    aplicacion.repositorioGrupos.listar(caja) to
                        aplicacion.repositorioGrupos.obtenerConfiguracion(caja)
                }
                gruposTurno = resultado.first
                configuracionRotacion = resultado.second
                mensajeActividad = mensajeExito
                errorActividad = false
            } else {
                mensajeActividad = fallo.message ?: "No se pudo actualizar el turno de grupos."
                errorActividad = true
            }
        }
    }
