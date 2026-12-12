package com.larrysuarez.sirca.domain.model

/** Gasto pagado para organizar una actividad de recaudación. */
data class GastoActividad(
    val id: String,
    val actividadId: String,
    val concepto: String,
    val monto: String,
    val pagadoPor: String,
    val registradoPor: String,
    val fechaMillis: Long
)

/** Resumen financiero propio de una actividad. */
data class ResumenActividad(
    val actividad: ActividadCaja,
    val totalCargos: String,
    val totalRecibido: String,
    val pendiente: String,
    val totalGastos: String,
    val resultadoNeto: String
)
