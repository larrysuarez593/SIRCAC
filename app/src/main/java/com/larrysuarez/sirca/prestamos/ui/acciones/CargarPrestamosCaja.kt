package com.larrysuarez.sirca.prestamos.ui.acciones

import com.larrysuarez.sirca.ui.navigation.MainActivity
import com.larrysuarez.sirca.ui.navigation.DatosCajaEnCarga

import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo

internal fun MainActivity.cargarPrestamosCaja(caja: String, datos: DatosCajaEnCarga) {
    if (!datos.tienePermisosDePrestamos()) return
    try {
        val prestamosCaja = aplicacion.repositorioPrestamos.listarPorCaja(caja)
        datos.separarPrestamosPorEstado(prestamosCaja)
        datos.nombresSocios = cargarNombresSociosPrestamo(datos.prestamosParaRevisar())
    } catch (_: RuntimeException) {
        datos.marcarErrorPrestamos()
    }
}

private fun DatosCajaEnCarga.tienePermisosDePrestamos() = puedeAprobar || puedeValidar || puedeDesembolsar

private fun DatosCajaEnCarga.separarPrestamosPorEstado(prestamos: List<Prestamo>) {
    if (puedeAprobar) solicitudesPorAprobar = prestamos.filter { it.estado == EstadoPrestamo.SOLICITADO }
    if (puedeValidar) prestamosAprobados = prestamos.filter { it.estado == EstadoPrestamo.APROBADO }
    if (puedeDesembolsar) {
        prestamosListosParaDesembolso = prestamos.filter { it.estado == EstadoPrestamo.EN_PAPELEO }
        prestamosDesembolsados = prestamos.filter { it.estado == EstadoPrestamo.DESEMBOLSADO }
    }
}

private fun DatosCajaEnCarga.prestamosParaRevisar() = solicitudesPorAprobar + prestamosAprobados +
    prestamosListosParaDesembolso + prestamosDesembolsados

private fun MainActivity.cargarNombresSociosPrestamo(prestamos: List<Prestamo>) =
    prestamos.associate { prestamo -> prestamo.id to nombreSocioPrestamo(prestamo.socioId) }

private fun MainActivity.nombreSocioPrestamo(socioId: String): String = try {
    aplicacion.repositorioSocios.obtenerPorId(socioId).map { it.nombre }.orElse("Socio sin nombre")
} catch (_: RuntimeException) {
    "Socio sin nombre"
}

private fun DatosCajaEnCarga.marcarErrorPrestamos() {
    if (puedeAprobar) {
        errorSolicitudes = true
        errores.add("No se pudieron cargar las solicitudes del comité.")
    }
    if (puedeValidar) {
        errorExpedientes = true
        errores.add("No se pudieron cargar los expedientes aprobados.")
    }
    if (puedeDesembolsar) {
        errorDesembolsos = true
        errorPagos = true
        errores.add("No se pudieron cargar los préstamos listos para desembolso.")
    }
}
