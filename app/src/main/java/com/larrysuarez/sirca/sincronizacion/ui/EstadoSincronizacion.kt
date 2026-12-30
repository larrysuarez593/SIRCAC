package com.larrysuarez.sirca.sincronizacion.ui

sealed interface EstadoSincronizacion {
    data object Comprobando : EstadoSincronizacion
    data object NoVinculado : EstadoSincronizacion
    data class Vinculado(val sincronizacionSolicitada: Boolean = false) : EstadoSincronizacion
}

internal fun resolverEstadoSincronizacion(tieneToken: Boolean): EstadoSincronizacion =
    if (tieneToken) {
        EstadoSincronizacion.Vinculado()
    } else {
        EstadoSincronizacion.NoVinculado
    }

internal fun marcarSincronizacionSolicitada(actual: EstadoSincronizacion): EstadoSincronizacion =
    if (actual is EstadoSincronizacion.Vinculado) {
        actual.copy(sincronizacionSolicitada = true)
    } else {
        actual
    }
