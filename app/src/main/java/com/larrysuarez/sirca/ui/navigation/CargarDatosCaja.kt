package com.larrysuarez.sirca.ui.navigation

import com.larrysuarez.sirca.aportes.ui.acciones.cargarAportesCaja
import com.larrysuarez.sirca.caja.ui.acciones.cargarArqueosCaja
import com.larrysuarez.sirca.caja.ui.acciones.cargarCustodiaCaja

import com.larrysuarez.sirca.actividades.ui.acciones.cargarActividadesCaja
import com.larrysuarez.sirca.prestamos.ui.acciones.cargarPrestamosCaja

internal fun MainActivity.cargarDatosCaja(caja: String, socioId: String) {
    ejecutorConsultas.execute {
        val datos = cargarDatosSesion(caja, socioId)
        ejecutorPrincipal.execute { aplicarDatosCaja(caja, socioId, datos) }
    }
}

private fun MainActivity.cargarDatosSesion(caja: String, socioId: String): DatosCajaEnCarga {
    val datos = DatosCajaEnCarga()
    cargarDatosFinancieros(caja, socioId, datos)
    cargarPermisosCaja(socioId, datos)
    cargarCatalogoSociosCaja(caja, datos)
    cargarAportesCaja(caja, datos)
    cargarActividadesCaja(caja, datos)
    cargarArqueosCaja(caja, datos)
    cargarCustodiaCaja(caja, socioId, datos)
    cargarPrestamosCaja(caja, datos)
    cargarProximoVencimiento(socioId, datos)
    return datos
}
