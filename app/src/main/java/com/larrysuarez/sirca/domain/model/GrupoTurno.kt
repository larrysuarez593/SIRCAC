package com.larrysuarez.sirca.domain.model

/** Grupo y socios que comparten un turno de actividades. */
data class GrupoTurno(
    val id: String,
    val nombre: String,
    val ordenRotacion: Int,
    val sociosIds: List<String>
)

data class ConfiguracionRotacion(
    val mesInicioMillis: Long,
    val activa: Boolean
)
