package com.larrysuarez.sirca.domain.model

/** Importe que un socio debe por productos o participaciones de una actividad. */
data class CargoActividad(
    val id: String,
    val actividadId: String,
    val socioId: String,
    val concepto: String,
    val cantidad: Int,
    val precioUnitario: String,
    val monto: String,
    val registradoPor: String,
    val fechaMillis: Long
)
