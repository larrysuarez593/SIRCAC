package com.larrysuarez.sirca.domain.model

/** Pago parcial o total recibido para una actividad. */
data class PagoActividad(
    val id: String,
    val actividadId: String,
    val socioId: String,
    val monto: String,
    val observacion: String,
    val registradoPor: String,
    val fechaMillis: Long
)
