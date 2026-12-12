package com.larrysuarez.sirca.domain.model

import java.util.Calendar

/** Regla pura para elegir el grupo responsable de un mes según el orden configurado. */
object CalculadorRotacionGrupos {
    @JvmStatic
    fun sugerir(
        grupos: List<GrupoTurno>,
        mesInicioMillis: Long,
        fechaActividadMillis: Long
    ): GrupoTurno? {
        if (grupos.isEmpty() || mesInicioMillis <= 0L || fechaActividadMillis <= 0L) return null
        val inicio = Calendar.getInstance().apply { timeInMillis = mesInicioMillis }
        val objetivo = Calendar.getInstance().apply { timeInMillis = fechaActividadMillis }
        val indiceInicio = inicio.get(Calendar.YEAR) * 12 + inicio.get(Calendar.MONTH)
        val indiceObjetivo = objetivo.get(Calendar.YEAR) * 12 + objetivo.get(Calendar.MONTH)
        val indiceGrupo = Math.floorMod(indiceObjetivo - indiceInicio, grupos.size)
        return grupos[indiceGrupo]
    }
}
