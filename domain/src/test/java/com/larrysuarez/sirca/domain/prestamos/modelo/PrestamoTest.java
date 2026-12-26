package com.larrysuarez.sirca.domain.prestamos.modelo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import org.junit.Test;

/** Pruebas de validación e inmutabilidad del modelo financiero del préstamo. */
public class PrestamoTest {

    @Test
    public void conservaLosDatosRecibidos() {
        Prestamo prestamo = prestamoDesembolsado();

        assertEquals("prestamo-1", prestamo.getId());
        assertEquals(Dinero.de("1000.00"), prestamo.getMontoBase());
        assertEquals(5, prestamo.getPlazoMeses());
        assertEquals(EstadoPrestamo.DESEMBOLSADO, prestamo.getEstado());
        assertEquals(Dinero.de("1000.00"), prestamo.getSaldoPendiente());
        assertEquals(Dinero.de("0.00"), prestamo.getMoraPendiente());
        assertEquals(Dinero.de("0.00"), prestamo.getInteresPendiente());
    }

    @Test
    public void conDevengoDevuelveUnaCopiaConLosValoresNuevos() {
        Prestamo original = prestamoDesembolsado();
        Prestamo actualizado = original.conDevengo(
                Dinero.de("5.00"),
                Dinero.de("20.00"),
                2000L
        );

        assertEquals(Dinero.de("0.00"), original.getMoraPendiente());
        assertEquals(Dinero.de("0.00"), original.getInteresPendiente());
        assertEquals(Dinero.de("5.00"), actualizado.getMoraPendiente());
        assertEquals(Dinero.de("20.00"), actualizado.getInteresPendiente());
        assertEquals(2000L, actualizado.getProximoVencimiento());
    }

    @Test
    public void rechazaIdentificadorVacio() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Prestamo(
                        " ", Dinero.de("1000"), 5, EstadoPrestamo.SOLICITADO,
                        Dinero.de("0"), 0L, Dinero.de("0"), Dinero.de("0")
                )
        );
    }

    @Test
    public void rechazaPlazoNoPositivo() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Prestamo(
                        "prestamo-1", Dinero.de("1000"), 0, EstadoPrestamo.SOLICITADO,
                        Dinero.de("0"), 0L, Dinero.de("0"), Dinero.de("0")
                )
        );
    }

    @Test
    public void soloPermiteDevengarPrestamosDesembolsados() {
        Prestamo solicitado = new Prestamo(
                "prestamo-2", Dinero.de("1000"), 5, EstadoPrestamo.SOLICITADO,
                Dinero.de("0"), 0L, Dinero.de("0"), Dinero.de("0")
        );

        assertThrows(
                IllegalStateException.class,
                () -> solicitado.conDevengo(Dinero.de("1"), Dinero.de("1"), 1000L)
        );
    }

    /** Crea el préstamo base que usan las pruebas de este archivo. */
    private static Prestamo prestamoDesembolsado() {
        return new Prestamo(
                "prestamo-1",
                Dinero.de("1000.00"),
                5,
                EstadoPrestamo.DESEMBOLSADO,
                Dinero.de("1000.00"),
                1000L,
                Dinero.de("0.00"),
                Dinero.de("0.00")
        );
    }

    @Test
    public void conPagoMarcaComoCanceladoCuandoYaNoHayDeuda() {
        Prestamo actualizado = prestamoDesembolsado().conPago(
                Dinero.de("0.00"),
                Dinero.de("0.00"),
                Dinero.de("0.00")
        );

        assertEquals(EstadoPrestamo.CANCELADO, actualizado.getEstado());
    }

    @Test
    public void conPagoConservaEstadoDesembolsadoSiQuedaDeuda() {
        Prestamo actualizado = prestamoDesembolsado().conPago(
                Dinero.de("500.00"),
                Dinero.de("0.00"),
                Dinero.de("0.00")
        );

        assertEquals(EstadoPrestamo.DESEMBOLSADO, actualizado.getEstado());
        assertEquals(Dinero.de("500.00"), actualizado.getSaldoPendiente());
    }
}
