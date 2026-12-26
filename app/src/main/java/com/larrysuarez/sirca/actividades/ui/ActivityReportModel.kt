package com.larrysuarez.sirca.actividades.ui

import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.actividades.modelo.ResumenActividad
import java.util.Calendar

internal data class ActivityReport(
    val actividades: List<ResumenActividad>,
    val recibido: Dinero,
    val gastos: Dinero,
    val pendiente: Dinero,
    val resultadoNeto: Dinero
)

internal fun crearResumenReporteActividades(
    resumenes: List<ResumenActividad>,
    periodo: String,
    grupo: String
): ActivityReport {
    val actividades = resumenes.filter { coincideConFiltros(it, periodo, grupo) }
    val cargos = totalizar(actividades) { it.totalCargos }
    val recibido = totalizar(actividades) { it.totalRecibido }
    val gastos = totalizar(actividades) { it.totalGastos }
    val pendiente = totalizar(actividades) { it.pendiente }
    return ActivityReport(actividades, recibido, gastos, pendiente, cargos.restar(gastos))
}

private fun coincideConFiltros(resumen: ResumenActividad, periodo: String, grupo: String): Boolean {
    val anio = Calendar.getInstance().apply { timeInMillis = resumen.actividad.fechaMillis }
        .get(Calendar.YEAR)
    val coincideAnio = periodo.isBlank() || periodo.toIntOrNull() == anio
    val coincideGrupo = grupo.isBlank() || resumen.actividad.grupoResponsable
        .contains(grupo.trim(), ignoreCase = true)
    return coincideAnio && coincideGrupo
}

private fun totalizar(actividades: List<ResumenActividad>, importe: (ResumenActividad) -> String): Dinero =
    actividades.fold(Dinero.de("0.00")) { total, resumen -> total.sumar(Dinero.de(importe(resumen))) }
