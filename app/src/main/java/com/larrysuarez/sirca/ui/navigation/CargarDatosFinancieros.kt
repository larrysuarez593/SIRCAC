package com.larrysuarez.sirca.ui.navigation

internal fun MainActivity.cargarDatosFinancieros(caja: String, socioId: String, datos: DatosCajaEnCarga) {
    cargarMovimientosYCartera(caja, datos)
    cargarPrestamosDelSocio(socioId, datos)
}

internal fun MainActivity.cargarProximoVencimiento(socioId: String, datos: DatosCajaEnCarga) {
    try {
        datos.siguienteFecha = aplicacion.repositorioPrestamos
            .obtenerProximoVencimientoPorSocio(socioId)
            .map { it.proximoVencimiento }
            .orElse(null)
    } catch (exception: RuntimeException) {
        datos.errorProximo = true
        datos.errores.add("No se pudo consultar el próximo vencimiento.")
    }
}

private fun MainActivity.cargarMovimientosYCartera(caja: String, datos: DatosCajaEnCarga) {
    try {
        datos.historial = aplicacion.repositorioMovimientosCaja.listarPorCaja(caja, 30)
    } catch (exception: RuntimeException) {
        datos.errores.add("No se pudo cargar el historial de movimientos.")
    }
    try {
        datos.saldoCartera = aplicacion.repositorioPrestamos.calcularCarteraActivaCaja(caja).toString()
    } catch (exception: RuntimeException) {
        datos.errores.add("No se pudo calcular la cartera activa.")
    }
}

private fun MainActivity.cargarPrestamosDelSocio(socioId: String, datos: DatosCajaEnCarga) {
    try {
        datos.prestamos = aplicacion.repositorioPrestamos.listarPorSocio(socioId)
    } catch (exception: RuntimeException) {
        datos.errorPrestamosLocal = true
        datos.errores.add("No se pudieron consultar tus préstamos.")
    }
}

