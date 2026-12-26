package com.larrysuarez.sirca.actividades.ui.acciones

import com.larrysuarez.sirca.ui.navigation.DatosCajaEnCarga
import com.larrysuarez.sirca.ui.navigation.MainActivity

internal fun MainActivity.cargarActividadesCaja(caja: String, datos: DatosCajaEnCarga) {
    if (!datos.puedeActividades) return
    try {
        datos.resumenes = aplicacion.repositorioActividades.listarResumenPorCaja(caja)
        datos.actividades = datos.resumenes.map { it.actividad }
        datos.grupos = aplicacion.repositorioGrupos.listar(caja)
        datos.configRotacion = aplicacion.repositorioGrupos.obtenerConfiguracion(caja)
    } catch (_: RuntimeException) {
        datos.errorActividadesLocal = true
        datos.errores.add("No se pudieron cargar las actividades.")
    }
}
