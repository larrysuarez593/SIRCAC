package com.larrysuarez.sirca.domain.model

/** Actividad de recaudación, independiente de préstamos y ahorros formales. */
data class ActividadCaja(
    val id: String,
    val nombreCaja: String,
    val nombre: String,
    val tipo: Tipo,
    val descripcion: String,
    val fechaMillis: Long,
    val grupoResponsable: String,
    val asignacionGrupo: AsignacionGrupo,
    val estado: Estado,
    val creadoPor: String,
    val creadoEnMillis: Long
) {
    enum class Tipo { COMIDA, RIFA, OTRA }
    enum class AsignacionGrupo { MANUAL, ROTACION }
    enum class Estado { ABIERTA, CERRADA }
}
