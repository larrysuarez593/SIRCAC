package com.larrysuarez.sirca.aportes.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.DatosCajaEnCarga

internal fun MainActivity.cargarAportesCaja(caja: String, datos: DatosCajaEnCarga) {
    if (!datos.puedeAhorro) return
    try {
        datos.aportesRecientes = aplicacion.repositorioAportes.listarPorCaja(caja, 30)
        datos.totalAportes = aplicacion.repositorioAportes.totalPorCaja(caja).toString()
    } catch (_: RuntimeException) {
        datos.errorAportesLocal = true
        datos.errores.add("No se pudo consultar el historial de ahorros.")
    }
}
