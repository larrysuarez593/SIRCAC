package com.larrysuarez.sirca.caja.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.DatosCajaEnCarga

internal fun MainActivity.cargarArqueosCaja(caja: String, datos: DatosCajaEnCarga) {
    if (!datos.puedeArqueo) return
    try {
        datos.arqueosRecientes = aplicacion.repositorioArqueosCaja.listarPorCaja(caja, 20)
        datos.nombresOperadores = datos.arqueosRecientes.associate { arqueo ->
            arqueo.realizadoPor to nombreOperadorArqueo(arqueo.realizadoPor)
        }
    } catch (_: RuntimeException) {
        datos.errorArqueosLocal = true
        datos.errores.add("No se pudo consultar el historial de arqueos.")
    }
}

private fun MainActivity.nombreOperadorArqueo(socioId: String): String =
    aplicacion.repositorioSocios.obtenerPorId(socioId).map { it.nombre }.orElse("Directivo")
