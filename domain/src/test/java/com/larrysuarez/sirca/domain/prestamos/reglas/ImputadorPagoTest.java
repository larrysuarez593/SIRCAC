package com.larrysuarez.sirca.domain.prestamos.reglas;

import com.larrysuarez.sirca.domain.prestamos.modelo.EstadoPrestamo;
import com.larrysuarez.sirca.domain.prestamos.modelo.Prestamo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.larrysuarez.sirca.domain.comun.util.Dinero;

import org.junit.Test;

/** Pruebas del orden de prelación al aplicar un pago. */
public class ImputadorPagoTest {

    private final ImputadorPago imputador = new ImputadorPago();

    @Test
    public void aplicaElPagoEnOrdenMoraInteresYCapital() {
        Prestamo original = prestamo("10000.00", "20.40", "20.00");
        ResultadoPago resultado = imputador.imputar(original, Dinero.de("100.00"));

        assertEquals("20.40", resultado.getImputacion().getEnMora().toString());
        assertEquals("20.00", resultado.getImputacion().getEnInteres().toString());
        assertEquals("59.60", resultado.getImputacion().getEnCapital().toString());
        assertEquals("0.00", resultado.getImputacion().getNoAplicado().toString());
        assertEquals("9940.40", resultado.getPrestamo().getSaldoPendiente().toString());
        assertEquals("0.00", resultado.getPrestamo().getMoraPendiente().toString());
        assertEquals("0.00", resultado.getPrestamo().getInteresPendiente().toString());
        // La instancia original se conserva sin cambios.
        assertEquals("10000.00", original.getSaldoPendiente().toString());
    }

    @Test
    public void pagoPequenoCubreSoloLaMora() {
        ResultadoPago resultado = imputador.imputar(
                prestamo("10000.00", "20.40", "20.00"),
                Dinero.de("10.00")
        );

        assertEquals("10.00", resultado.getImputacion().getEnMora().toString());
        assertEquals("0.00", resultado.getImputacion().getEnInteres().toString());
        assertEquals("0.00", resultado.getImputacion().getEnCapital().toString());
        assertEquals("10.40", resultado.getPrestamo().getMoraPendiente().toString());
    }

    @Test
    public void pagoQueCubreMoraEInteresAplicaElRestoACapital() {
        ResultadoPago resultado = imputador.imputar(
                prestamo("10000.00", "20.40", "20.00"),
                Dinero.de("50.40")
        );

        assertEquals("20.40", resultado.getImputacion().getEnMora().toString());
        assertEquals("20.00", resultado.getImputacion().getEnInteres().toString());
        assertEquals("10.00", resultado.getImputacion().getEnCapital().toString());
    }

    @Test
    public void cancelaElPrestamoAlCubrirTodaLaDeuda() {
        ResultadoPago resultado = imputador.imputar(
                prestamo("100.00", "20.40", "20.00"),
                Dinero.de("140.40")
        );

        assertEquals(EstadoPrestamo.CANCELADO, resultado.getPrestamo().getEstado());
        assertEquals("140.40", resultado.getImputacion().getTotalAplicado().toString());
    }

    @Test
    public void informaElExcedenteSinAplicarloAlPrestamo() {
        ResultadoPago resultado = imputador.imputar(
                prestamo("100.00", "20.40", "20.00"),
                Dinero.de("200.00")
        );

        assertEquals(EstadoPrestamo.CANCELADO, resultado.getPrestamo().getEstado());
        assertEquals("140.40", resultado.getImputacion().getTotalAplicado().toString());
        assertEquals("59.60", resultado.getImputacion().getNoAplicado().toString());
    }

    @Test
    public void rechazaPagosNegativos() {
        assertThrows(
                IllegalArgumentException.class,
                () -> imputador.imputar(prestamo("100.00", "0.00", "0.00"), Dinero.de("-1"))
        );
    }

    @Test
    public void rechazaPagosEnPrestamosNoDesembolsados() {
        Prestamo solicitado = new Prestamo(
                "pago-test", Dinero.de("100.00"), 5, EstadoPrestamo.SOLICITADO,
                Dinero.de("0.00"), 0L, Dinero.de("0.00"), Dinero.de("0.00")
        );

        assertThrows(
                IllegalStateException.class,
                () -> imputador.imputar(solicitado, Dinero.de("10.00"))
        );
    }

    @Test
    public void pagoCeroNoReduceNingunSaldo() {
        ResultadoPago resultado = imputador.imputar(
                prestamo("100.00", "20.40", "20.00"),
                Dinero.de("0.00")
        );

        assertEquals("0.00", resultado.getImputacion().getTotalAplicado().toString());
        assertEquals("100.00", resultado.getPrestamo().getSaldoPendiente().toString());
    }

    /** Crea un préstamo desembolsado con los saldos indicados. */
    private static Prestamo prestamo(String saldo, String mora, String interes) {
        return new Prestamo(
                "pago-test",
                Dinero.de("10000.00"),
                10,
                EstadoPrestamo.DESEMBOLSADO,
                Dinero.de(saldo),
                1000L,
                Dinero.de(mora),
                Dinero.de(interes)
        );
    }
}
