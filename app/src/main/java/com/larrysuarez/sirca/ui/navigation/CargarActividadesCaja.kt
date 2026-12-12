package com.larrysuarez.sirca.ui.navigation

internal fun MainActivity.cargarActividadesCaja(caja: String, datos: DatosCajaEnCarga) {
    if (!datos.puedeActividades) return
    try {
        datos.resumenes = aplicacion.repositorioActividades.listarResumenPorCaja(caja)
        datos.actividades = datos.resumenes.map { it.actividad }
        datos.grupos = aplicacion.repositorioGrupos.listar(caja)
        datos.configRotacion = aplicacion.repositorioGrupos.obtenerConfiguracion(caja)
    } catch (exception: RuntimeException) {
        datos.errorActividadesLocal = true
        datos.errores.add("No se pudieron cargar las actividades.")
    }
}
