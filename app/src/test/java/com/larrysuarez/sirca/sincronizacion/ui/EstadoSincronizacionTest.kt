package com.larrysuarez.sirca.sincronizacion.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class EstadoSincronizacionTest {

    @Test
    fun resolverEstadoSincronizacion_conToken_devuelveVinculado() {
        val resultado = resolverEstadoSincronizacion(tieneToken = true)
        assertEquals(EstadoSincronizacion.Vinculado(sincronizacionSolicitada = false), resultado)
    }

    @Test
    fun resolverEstadoSincronizacion_sinToken_devuelveNoVinculado() {
        val resultado = resolverEstadoSincronizacion(tieneToken = false)
        assertEquals(EstadoSincronizacion.NoVinculado, resultado)
    }

    @Test
    fun marcarSincronizacionSolicitada_conVinculado_actualizaEstado() {
        val inicial = EstadoSincronizacion.Vinculado(sincronizacionSolicitada = false)
        val resultado = marcarSincronizacionSolicitada(inicial)
        assertEquals(EstadoSincronizacion.Vinculado(sincronizacionSolicitada = true), resultado)
    }

    @Test
    fun marcarSincronizacionSolicitada_conNoVinculado_mantieneEstado() {
        val inicial = EstadoSincronizacion.NoVinculado
        val resultado = marcarSincronizacionSolicitada(inicial)
        assertEquals(EstadoSincronizacion.NoVinculado, resultado)
    }

    @Test
    fun marcarSincronizacionSolicitada_conComprobando_mantieneEstado() {
        val inicial = EstadoSincronizacion.Comprobando
        val resultado = marcarSincronizacionSolicitada(inicial)
        assertEquals(EstadoSincronizacion.Comprobando, resultado)
    }
}
