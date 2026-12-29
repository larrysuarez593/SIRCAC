package com.larrysuarez.sirca.caja.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.DatosCajaEnCarga

internal fun MainActivity.cargarCustodiaCaja(caja: String, socioId: String, datos: DatosCajaEnCarga) {
    if (!datos.puedeDesembolsar) return
    try {
        datos.aperturaRegistrada = aplicacion.repositorioCustodiaEfectivo.tieneSaldoApertura(caja, socioId)
        datos.saldoDeCustodia = aplicacion.repositorioCustodiaEfectivo
            .calcularSaldoDisponible(caja, socioId).toString()
        datos.enTransito = aplicacion.repositorioCustodiaEfectivo
            .calcularEfectivoEnTransito(caja).toString()
        datos.historialCustodia = aplicacion.repositorioCustodiaEfectivo.listarPorCustodio(caja, socioId)
        cargarCustodiosActivos(caja, socioId, datos)
    } catch (_: RuntimeException) {
        datos.errorCustodiaLocal = true
        datos.errores.add("No se pudo cargar la custodia de efectivo.")
    }
}

private fun MainActivity.cargarCustodiosActivos(caja: String, socioId: String, datos: DatosCajaEnCarga) {
    val activos = aplicacion.repositorioSocios.listarCustodiosActivosPorCaja(caja)
    datos.custodios = activos.filter { it.id != socioId }.map { it.id to it.nombre }
    datos.nombresCustodiosCaja = activos.associate { it.id to it.nombre }
}
