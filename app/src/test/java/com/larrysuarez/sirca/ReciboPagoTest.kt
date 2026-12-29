package com.larrysuarez.sirca

import com.larrysuarez.sirca.domain.comun.util.Dinero
import com.larrysuarez.sirca.domain.caja.modelo.DatosCaja
import com.larrysuarez.sirca.reportes.exportacion.ReciboPago
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReciboPagoTest {

    @Test
    fun creaReciboPagoConFormatoYTotalesCorrectos() {
        val caja = DatosCaja("Caja Rural Esperanza", "08011990123456", "Valle de Ángeles", "2233-4455")
        val recibo = ReciboPago(
            caja = caja,
            socio = "Juan Pérez",
            dniSocio = "0801-1990-12345",
            prestamoId = "P-101",
            custodio = "María López",
            fechaMillis = System.currentTimeMillis(),
            montoRecibido = Dinero.de("1020.00"),
            aplicadoMora = Dinero.de("0.00"),
            aplicadoInteres = Dinero.de("20.00"),
            aplicadoCapital = Dinero.de("1000.00"),
            saldoCapital = Dinero.de("9000.00")
        )

        assertNotNull(recibo.numero)
        assertTrue(recibo.numero.isNotEmpty())
        assertEquals(8, recibo.numero.length)
        assertEquals("Caja Rural Esperanza", recibo.caja.nombre)
        assertEquals("Juan Pérez", recibo.socio)
        assertEquals("1020.00", recibo.montoRecibido.toString())

        val sumaAplicada = recibo.aplicadoMora
            .sumar(recibo.aplicadoInteres)
            .sumar(recibo.aplicadoCapital)
        assertEquals(recibo.montoRecibido.toString(), sumaAplicada.toString())
    }
}
