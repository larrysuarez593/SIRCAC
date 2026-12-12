package com.larrysuarez.sirca.ui.navigation

internal fun MainActivity.cargarCatalogoSociosCaja(caja: String, datos: DatosCajaEnCarga) {
    if (!datos.puedeGestion) return
    try {
        datos.miembrosCaja = aplicacion.repositorioSocios.listarPorCaja(caja)
    } catch (exception: RuntimeException) {
        datos.errorSociosLocal = true
        datos.errores.add("No se pudo cargar el catálogo de socios.")
    }
}
