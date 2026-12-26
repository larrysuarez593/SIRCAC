package com.larrysuarez.sirca.actividades.ui.acciones

import android.os.SystemClock
import androidx.lifecycle.lifecycleScope
import com.larrysuarez.sirca.domain.actividades.casosdeuso.GestionarGruposTurnoUseCase.EstadoGrupos
import com.larrysuarez.sirca.ui.navigation.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainActivity.crearGrupoTurno(nombre: String, socioIds: List<String>) {
    ejecutarCambioGrupo("Grupo creado.") {
        aplicacion.gestionarGruposTurnoUseCase.crear(
            nombre, socioIds, SystemClock.elapsedRealtime()
        )
    }
}

internal fun MainActivity.actualizarGrupoTurno(grupoId: String, socioIds: List<String>) {
    ejecutarCambioGrupo("Integrantes del grupo actualizados.") {
        aplicacion.gestionarGruposTurnoUseCase.actualizarIntegrantes(
            grupoId, socioIds, SystemClock.elapsedRealtime()
        )
    }
}

internal fun MainActivity.moverGrupoTurno(grupoId: String, desplazamiento: Int) {
    ejecutarCambioGrupo("Orden de grupos actualizado.") {
        aplicacion.gestionarGruposTurnoUseCase.mover(
            grupoId, desplazamiento, SystemClock.elapsedRealtime()
        )
    }
}

internal fun MainActivity.configurarRotacion(mesInicioMillis: Long, activa: Boolean) {
    ejecutarCambioGrupo(if (activa) "Rotación automática activada." else "Rotación automática pausada.") {
        aplicacion.gestionarGruposTurnoUseCase.configurarRotacion(
            mesInicioMillis, activa, SystemClock.elapsedRealtime()
        )
    }
}

private fun MainActivity.ejecutarCambioGrupo(mensajeExito: String, accion: () -> EstadoGrupos) {
    if (!puedeGestionarActividades || procesandoActividad) return
    procesandoActividad = true
    mensajeActividad = null
    errorActividad = false
    lifecycleScope.launch {
        try {
            val estado = withContext(Dispatchers.IO) { accion() }
            gruposTurno = estado.grupos
            configuracionRotacion = estado.configuracion
            mensajeActividad = mensajeExito
            errorActividad = false
        } catch (exception: Exception) {
            mensajeActividad = exception.message ?: "No se pudo actualizar el turno de grupos."
            errorActividad = true
        } finally {
            procesandoActividad = false
        }
    }
}
